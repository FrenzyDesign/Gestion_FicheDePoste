// Captures automatiques de l'application "Gestion des fiches de poste"
// Lance par Faire_Captures.bat - utilise Microsoft Edge deja installe sur le PC.
const { chromium } = require('playwright-core');
const fs = require('fs');
const path = require('path');

const RACINE = path.resolve(__dirname, '..');
const SORTIE = path.join(RACINE, 'captures');
const URL_APP = 'http://localhost:4200';
const comptes = JSON.parse(fs.readFileSync(path.join(RACINE, 'comptes_captures.json'), 'utf8'));
const LIBELLES = { RH: 'Responsable RH', MANAGER: 'Manager', DCH: 'Direction CH', AUDIT: 'Audit', ADMIN: 'Administrateur', AGENT: 'Agent' };

fs.mkdirSync(SORTIE, { recursive: true });
const pause = (ms) => new Promise((r) => setTimeout(r, ms));
const bilan = [];

async function photo(page, nom) {
  await pause(900); // laisse finir les animations
  await page.screenshot({ path: path.join(SORTIE, nom) });
  bilan.push('  OK   ' + nom);
}

async function etape(nom, fn) {
  try { await fn(); }
  catch (e) { bilan.push('  ECHEC ' + nom + ' : ' + e.message.split('\n')[0]); }
}

async function connexion(browser, role, viewport = { width: 1920, height: 1080 }) {
  const c = comptes[role];
  if (!c || !c.email || c.email.includes('...')) throw new Error('compte ' + role + ' non renseigne dans comptes_captures.json');
  const ctx = await browser.newContext({ viewport, deviceScaleFactor: 1, locale: 'fr-FR' });
  const page = await ctx.newPage();
  await page.goto(URL_APP + '/login', { waitUntil: 'networkidle' });
  await page.fill('input[formcontrolname="email"]', c.email);
  await page.fill('input[formcontrolname="password"]', c.password);
  await page.click('button[type="submit"]');
  await page.waitForURL('**/dashboard**', { timeout: 20000 });
  await page.waitForLoadState('networkidle');
  await pause(1200);
  // Passe sur le bon role si le compte en a plusieurs
  const actuel = (await page.locator('.user-role-label').first().innerText()).trim();
  if (actuel !== LIBELLES[role]) {
    await page.click('.user-zone');
    await page.locator('.role-option', { hasText: LIBELLES[role] }).first().click();
    await page.waitForLoadState('networkidle');
    await pause(1200);
  }
  return { ctx, page };
}

async function menu(page, libelle) {
  await page.locator('.sidebar-item', { hasText: libelle }).first().click();
  await page.waitForLoadState('networkidle');
  await pause(1000);
}

(async () => {
  const browser = await chromium.launch({ channel: 'msedge', headless: true });

  await etape('connexion', async () => {
    const ctx = await browser.newContext({ viewport: { width: 1920, height: 1080 } });
    const page = await ctx.newPage();
    await page.goto(URL_APP + '/login', { waitUntil: 'networkidle' });
    await photo(page, '01_page_connexion.png');
    await page.goto(URL_APP + '/page-inexistante', { waitUntil: 'networkidle' });
    await photo(page, '12_page_404.png');
    await ctx.close();
  });

  await etape('RH', async () => {
    const { ctx, page } = await connexion(browser, 'RH');
    await photo(page, '02_tableau_de_bord_rh.png');
    await etape('detail', async () => {
      await page.locator('.fiche-card').first().click();
      await page.waitForSelector('.modal-detail', { timeout: 8000 });
      await photo(page, '03_detail_fiche.png');
      await page.click('.modal-close-btn');
    });
    await etape('creation', async () => { await menu(page, 'Créer une fiche'); await photo(page, '04_formulaire_creation.png'); });
    await etape('recherche', async () => { await menu(page, 'Rechercher'); await photo(page, '05_recherche.png'); });
    await etape('soumettre', async () => { await menu(page, 'Soumettre'); await photo(page, '13_rh_soumettre.png'); });
    await etape('theme', async () => {
      await page.goto(URL_APP + '/dashboard', { waitUntil: 'networkidle' }); await pause(1200);
      await page.click('.theme-btn'); await photo(page, '06_theme_sombre.png'); await page.click('.theme-btn');
    });
    await ctx.close();
  });

  await etape('mobile', async () => {
    const { ctx, page } = await connexion(browser, 'RH', { width: 390, height: 844 });
    await photo(page, '11_affichage_mobile.png');
    await ctx.close();
  });

  // Accueil du Manager : bandeau des fiches soumises qui attendent sa decision
  await etape('MANAGER accueil', async () => {
    const { ctx, page } = await connexion(browser, 'MANAGER');
    await photo(page, '14_manager_alertes.png');
    await ctx.close();
  });

  for (const [role, libelle, fichier] of [
    ['MANAGER', 'Valider', '07_manager_validation.png'],
    ['DCH', 'Approuver', '08_dch_approbation.png'],
  ]) {
    await etape(role, async () => {
      const { ctx, page } = await connexion(browser, role);
      await menu(page, libelle);
      await photo(page, fichier);
      await ctx.close();
    });
  }

  // Accueil de l'Auditeur : journal complet et alertes de securite ; puis l'historique des fiches
  await etape('AUDIT', async () => {
    const { ctx, page } = await connexion(browser, 'AUDIT');
    await photo(page, '09_audit_journal.png');
    await etape('historique', async () => { await menu(page, 'Historique'); await photo(page, '16_audit_historique.png'); });
    await ctx.close();
  });

  await etape('ADMIN', async () => {
    const { ctx, page } = await connexion(browser, 'ADMIN');
    await photo(page, '10_admin_utilisateurs.png');
    await etape('desactivation', async () => { await menu(page, 'Désactiver / réactiver'); await photo(page, '15_admin_desactivation.png'); });
    await ctx.close();
  });

  await browser.close();
  console.log('\n  Resultat des captures (dossier "captures") :\n');
  console.log(bilan.join('\n'));
})();
