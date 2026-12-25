package com.bhs.Gestion_FicheDePoste.service.pdf;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.bhs.Gestion_FicheDePoste.entity.FichePoste;
import com.bhs.Gestion_FicheDePoste.entity.Utilisateur;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.xobject.PdfImageXObject;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.AreaBreak;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.AreaBreakType;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;

/**
 * Génère le PDF des fiches de poste : une fiche = une page A4, aux couleurs de
 * la BHS.
 * Pour chaque fiche, la taille de police est choisie automatiquement (de 9,5 à
 * 7 pt)
 * afin que tout le contenu tienne sur la page ; en dernier recours, les textes
 * excessivement longs sont abrégés avec « … ».
 */
@Component
public class FichePostePdfGenerator {

    private static final Logger log = LoggerFactory.getLogger(FichePostePdfGenerator.class);

    // ----- Charte graphique BHS (couleurs relevées sur le logo) -----
    private static final Color VERT = new DeviceRgb(3, 129, 65);
    private static final Color VERT_CLAIR = new DeviceRgb(232, 244, 236);
    private static final Color ORANGE = new DeviceRgb(224, 120, 36);
    private static final Color TEXTE = new DeviceRgb(45, 45, 45);
    private static final Color GRIS = new DeviceRgb(120, 120, 120);
    private static final Color BORDURE = new DeviceRgb(190, 190, 190);

    // ----- Mise en page -----
    private static final float MARGE_HAUT = 30f;
    private static final float MARGE_BAS = 46f;
    private static final float MARGE_GAUCHE = 36f;
    private static final float MARGE_DROITE = 36f;

    /** Tailles de police essayées, de la plus grande à la plus petite. */
    private static final float[] TAILLES = { 9.5f, 9f, 8.5f, 8f, 7.5f, 7f };
    /**
     * Longueurs maximales d'un champ, essayées à la taille minimale si le contenu
     * déborde encore.
     */
    private static final int[] LIMITES = { 1500, 1100, 800, 550, 380, 260 };

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /**
     * Logo décodé une seule fois ; null si le fichier est absent (le PDF affiche
     * alors « BHS »).
     */
    private final ImageData logo;

    public FichePostePdfGenerator() {
        this.logo = chargerLogo();
    }

    // =====================================================================
    // API
    // =====================================================================

    public byte[] generer(List<FichePoste> fiches) {
        List<Vue> vues = fiches.stream().map(Vue::de).toList();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfDocument pdf = new PdfDocument(new PdfWriter(out));
            Document doc = nouveauDocument(pdf);
            Rendu base = new Rendu(pdf, logo);

            if (vues.isEmpty()) {
                doc.add(entete(base, "Aucune fiche à exporter"));
            }
            for (int i = 0; i < vues.size(); i++) {
                if (i > 0) {
                    doc.add(new AreaBreak(AreaBreakType.NEXT_PAGE));
                }
                Vue vue = vues.get(i);
                dessiner(doc, base.avec(choisirMise(vue)), vue);
            }
            ajouterDecor(pdf, doc, base);
            doc.close();
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Erreur lors de la génération du PDF", e);
        }
    }

    // =====================================================================
    // Choix de la taille de police : une fiche doit tenir sur une page
    // =====================================================================

    private record Mise(float taille, int limite) {
    }

    private Mise choisirMise(Vue vue) {
        for (float taille : TAILLES) {
            Mise m = new Mise(taille, Integer.MAX_VALUE);
            if (tientSurUnePage(vue, m)) {
                return m;
            }
        }
        float min = TAILLES[TAILLES.length - 1];
        for (int limite : LIMITES) {
            Mise m = new Mise(min, limite);
            if (tientSurUnePage(vue, m)) {
                return m;
            }
        }
        return new Mise(min, LIMITES[LIMITES.length - 1]);
    }

    /**
     * Dessine la fiche dans un PDF jetable et regarde si une 2e page a été
     * nécessaire.
     */
    private boolean tientSurUnePage(Vue vue, Mise mise) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfDocument pdf = new PdfDocument(new PdfWriter(out));
            Document doc = nouveauDocument(pdf);
            dessiner(doc, new Rendu(pdf, logo).avec(mise), vue);
            int pages = pdf.getNumberOfPages();
            doc.close();
            return pages <= 1;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Document nouveauDocument(PdfDocument pdf) {
        // immediateFlush = false : on peut revenir sur les pages (bandeau, pied de
        // page)
        Document doc = new Document(pdf, PageSize.A4, false);
        doc.setMargins(MARGE_HAUT, MARGE_DROITE, MARGE_BAS, MARGE_GAUCHE);
        return doc;
    }

    // =====================================================================
    // Contenu d'une fiche
    // =====================================================================

    private void dessiner(Document doc, Rendu r, Vue v) {
        doc.add(entete(r, "Fiche n° " + v.id() + "  ·  Version " + v.version()));

        Table identification = section("Identification du poste", r);
        ligne(identification, r, "Intitulé du poste", v.intitule());
        ligneDouble(identification, r, "Direction", v.direction(), "Département", v.departement());
        ligneDouble(identification, r, "Service", v.service(), "Rattachement hiérarchique", v.rattachement());
        ligneDouble(identification, r, "Statut", v.statut(), "Version", v.version());
        doc.add(identification);

        Table description = section("Description du poste", r);
        ligne(description, r, "Mission principale", v.mission());
        ligne(description, r, "Activités détaillées", v.activites());
        ligne(description, r, "Responsabilités", v.responsabilites());
        doc.add(description);

        Table profil = section("Profil recherché", r);
        ligne(profil, r, "Compétences techniques", v.competencesTechniques());
        ligne(profil, r, "Compétences comportementales (savoir-être)", v.competencesComportementales());
        ligneDouble(profil, r, "Niveau d'études requis", v.niveauEtudes(), "Expérience minimale", v.experience());
        ligne(profil, r, "Certifications", v.certifications());
        doc.add(profil);

        Table performance = section("Performance et risques", r);
        ligne(performance, r, "Indicateurs de performance (KPI)", v.kpis());
        ligne(performance, r, "Risques liés au poste", v.risques());
        doc.add(performance);

        Table suivi = section("Suivi du document", r);
        ligneDouble(suivi, r, "Créée par", v.createur(), "Date de création", v.dateCreation());
        ligneDouble(suivi, r, "Validée par", v.validateur(), "Approuvée par", v.approbateur());
        ligne(suivi, r, "Dernière mise à jour", v.dateMiseAJour());
        if (!v.motifRefus().isBlank()) {
            ligne(suivi, r, "Dernier motif de refus", v.motifRefus());
        }
        suivi.setMarginBottom(0);
        doc.add(suivi);
    }

    /** Titre « Fiche de poste » à gauche, logo de la BHS à droite. */
    private Table entete(Rendu r, String sousTitre) {
        Table t = new Table(UnitValue.createPercentArray(new float[] { 62, 38 })).useAllAvailableWidth();
        t.setMarginBottom(12);

        Cell gauche = new Cell().setBorder(Border.NO_BORDER).setPadding(0)
                .setVerticalAlignment(VerticalAlignment.MIDDLE);
        gauche.add(new Paragraph("Fiche de poste").setFont(r.gras).setFontSize(22).setFontColor(VERT).setMargin(0));
        gauche.add(new Paragraph(sousTitre).setFont(r.normal).setFontSize(9).setFontColor(GRIS)
                .setMargin(0).setMarginTop(2));
        t.addCell(gauche);

        Cell droite = new Cell().setBorder(Border.NO_BORDER).setPadding(0)
                .setVerticalAlignment(VerticalAlignment.MIDDLE);
        if (r.logo != null) {
            Image image = new Image(r.logo);
            image.scaleToFit(125, 58);
            image.setHorizontalAlignment(HorizontalAlignment.RIGHT);
            droite.add(image);
        } else {
            droite.add(new Paragraph("BHS").setFont(r.gras).setFontSize(28).setFontColor(VERT)
                    .setTextAlignment(TextAlignment.RIGHT).setMargin(0));
        }
        t.addCell(droite);
        return t;
    }

    // ----- Blocs réutilisables : un tableau à 2 colonnes par section -----

    private Table section(String titre, Rendu r) {
        Table t = new Table(UnitValue.createPercentArray(new float[] { 50, 50 })).useAllAvailableWidth();
        t.setMarginBottom(r.espace);
        Cell entete = new Cell(1, 2)
                .add(new Paragraph(titre).setFont(r.gras).setFontSize(r.taille + 1f).setFontColor(VERT)
                        .setTextAlignment(TextAlignment.CENTER).setMargin(0))
                .setBackgroundColor(VERT_CLAIR)
                .setBorder(new SolidBorder(BORDURE, 0.75f))
                .setPadding(r.pad);
        t.addCell(entete);
        return t;
    }

    /** Ligne sur toute la largeur. */
    private void ligne(Table t, Rendu r, String libelle, String valeur) {
        t.addCell(new Cell(1, 2).add(paragraphe(r, libelle, valeur))
                .setBorder(new SolidBorder(BORDURE, 0.75f)).setPadding(r.pad));
    }

    /** Deux champs courts côte à côte. */
    private void ligneDouble(Table t, Rendu r, String libelle1, String valeur1, String libelle2, String valeur2) {
        t.addCell(new Cell().add(paragraphe(r, libelle1, valeur1))
                .setBorder(new SolidBorder(BORDURE, 0.75f)).setPadding(r.pad));
        t.addCell(new Cell().add(paragraphe(r, libelle2, valeur2))
                .setBorder(new SolidBorder(BORDURE, 0.75f)).setPadding(r.pad));
    }

    /** « Libellé : » en gras suivi de la valeur ; « — » si la valeur est vide. */
    private Paragraph paragraphe(Rendu r, String libelle, String valeur) {
        boolean vide = valeur == null || valeur.isBlank();
        Text lib = new Text(libelle + " : ").setFont(r.gras);
        Text val = new Text(vide ? "—" : tronquer(valeur, r.limite)).setFont(r.normal);
        if (vide) {
            val.setFontColor(GRIS);
        }
        return new Paragraph().add(lib).add(val)
                .setFontSize(r.taille).setFontColor(TEXTE).setMargin(0).setMultipliedLeading(1.12f);
    }

    private static String tronquer(String s, int limite) {
        if (s.length() <= limite) {
            return s;
        }
        return s.substring(0, limite).stripTrailing() + "…";
    }

    // =====================================================================
    // Décor de chaque page : bandeau BHS en haut, pied de page
    // =====================================================================

    private void ajouterDecor(PdfDocument pdf, Document doc, Rendu r) {
        int total = pdf.getNumberOfPages();
        float largeur = PageSize.A4.getWidth();
        float hauteur = PageSize.A4.getHeight();
        String genere = "Généré le " + LocalDate.now().format(DATE);

        for (int i = 1; i <= total; i++) {
            PdfPage page = pdf.getPage(i);
            PdfCanvas canvas = new PdfCanvas(page);

            // Bandeau orange puis vert, comme les deux barres du logo
            canvas.saveState();
            canvas.setFillColor(ORANGE);
            canvas.rectangle(0, hauteur - 5, largeur, 5);
            canvas.fill();
            canvas.setFillColor(VERT);
            canvas.rectangle(0, hauteur - 10, largeur, 5);
            canvas.fill();
            // Filet au-dessus du pied de page
            canvas.setStrokeColor(BORDURE);
            canvas.setLineWidth(0.6f);
            canvas.moveTo(MARGE_GAUCHE, 38);
            canvas.lineTo(largeur - MARGE_DROITE, 38);
            canvas.stroke();
            canvas.restoreState();

            doc.showTextAligned(pied(r, "Banque de l'Habitat du Sénégal — Document interne"),
                    MARGE_GAUCHE, 25, i, TextAlignment.LEFT, VerticalAlignment.BOTTOM, 0);
            doc.showTextAligned(pied(r, genere),
                    largeur / 2, 25, i, TextAlignment.CENTER, VerticalAlignment.BOTTOM, 0);
            doc.showTextAligned(pied(r, "Page " + i + " de " + total),
                    largeur - MARGE_DROITE, 25, i, TextAlignment.RIGHT, VerticalAlignment.BOTTOM, 0);
        }
    }

    private Paragraph pied(Rendu r, String texte) {
        return new Paragraph(texte).setFont(r.normal).setFontSize(8).setFontColor(GRIS).setMargin(0);
    }

    // =====================================================================
    // Ressources liées à UN document PDF (polices, logo) + réglages d'une fiche
    // =====================================================================

    private static final class Rendu {
        final PdfFont normal;
        final PdfFont gras;
        final PdfImageXObject logo;
        final float taille;
        final float pad;
        final float espace;
        final int limite;

        /** Ressources du document, avec la plus grande taille par défaut. */
        Rendu(PdfDocument pdf, ImageData logoData) throws IOException {
            this.normal = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            this.gras = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            this.logo = logoData == null ? null : new PdfImageXObject(logoData);
            this.taille = TAILLES[0];
            this.pad = calculerPad(taille);
            this.espace = calculerEspace(taille);
            this.limite = Integer.MAX_VALUE;
        }

        private Rendu(Rendu base, Mise mise) {
            this.normal = base.normal;
            this.gras = base.gras;
            this.logo = base.logo;
            this.taille = mise.taille();
            this.pad = calculerPad(mise.taille());
            this.espace = calculerEspace(mise.taille());
            this.limite = mise.limite();
        }

        Rendu avec(Mise mise) {
            return new Rendu(this, mise);
        }

        private static float calculerPad(float taille) {
            return Math.max(2.5f, taille * 0.45f);
        }

        private static float calculerEspace(float taille) {
            return Math.max(5f, taille * 0.9f);
        }
    }

    // =====================================================================
    // Données d'une fiche, déjà converties en texte
    // =====================================================================

    private record Vue(String id, String intitule, String direction, String departement, String service,
            String rattachement, String mission, String activites, String responsabilites,
            String competencesTechniques, String competencesComportementales, String niveauEtudes,
            String experience, String certifications, String kpis, String risques, String statut,
            String version, String createur, String validateur, String approbateur,
            String dateCreation, String dateMiseAJour, String motifRefus) {

        static Vue de(FichePoste f) {
            return new Vue(
                    String.valueOf(f.getFiche_id()),
                    texte(f.getIntitule_poste()),
                    texte(f.getDirection()),
                    texte(f.getDepartement()),
                    texte(f.getService()),
                    texte(f.getRattachement_hierarchique()),
                    texte(f.getMission_principale()),
                    texte(f.getActivites_detaillees()),
                    texte(f.getResponsabilites()),
                    texte(f.getCompetences_techniques()),
                    texte(f.getCompetences_comportementales()),
                    texte(f.getNiveau_etudes()),
                    texte(f.getExperience_minimale()),
                    texte(f.getCertifications()),
                    texte(f.getKpis()),
                    texte(f.getRisques()),
                    texte(f.getStatut()),
                    String.valueOf(f.getVersion()),
                    nom(f.getCreateur(), ""),
                    nom(f.getValidateur(), "Non validée"),
                    nom(f.getApprobateur(), "Non approuvée"),
                    date(f.getCreated_at()),
                    date(f.getUpdated_at()),
                    texte(f.getMotif_refus()));
        }

        private static String texte(String s) {
            return s == null ? "" : s.replace("\r\n", "\n").replace('\r', '\n').strip();
        }

        private static String nom(Utilisateur u, String parDefaut) {
            return u == null || u.getUsername() == null ? parDefaut : u.getUsername();
        }

        private static String date(LocalDateTime d) {
            return d == null ? "" : d.format(DATE_HEURE);
        }
    }

    // =====================================================================
    // Logo
    // =====================================================================

    private static ImageData chargerLogo() {
        try (InputStream in = new ClassPathResource("images/logo-bhs.png").getInputStream()) {
            return ImageDataFactory.create(in.readAllBytes());
        } catch (Exception e) {
            log.warn(
                    "Logo BHS introuvable (src/main/resources/images/logo-bhs.png) : le PDF affichera le texte « BHS ». {}",
                    e.getMessage());
            return null;
        }
    }
}