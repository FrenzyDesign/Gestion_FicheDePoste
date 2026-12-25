import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from "@angular/router";
import { jwtInterceptorFn } from './interceptors/jwt.interceptor';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { routes } from './app.routes';
import { provideLottieOptions } from 'ngx-lottie';

export const appConfig: ApplicationConfig = {
  providers: [
      // Détection de changements basée sur zone.js : l'écran se met à jour dès qu'une réponse HTTP arrive
      provideZoneChangeDetection({ eventCoalescing: true }),

      provideRouter(routes),

      provideHttpClient(withInterceptors([jwtInterceptorFn])),

      provideLottieOptions({ player: () => import('lottie-web') })

  ]
};
