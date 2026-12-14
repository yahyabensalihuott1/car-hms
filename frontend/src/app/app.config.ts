import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners, provideZoneChangeDetection } from '@angular/core';
import { provideHttpClient, withXsrfConfiguration } from '@angular/common/http';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { registerLocaleData } from '@angular/common';
import localeFr from '@angular/common/locales/fr-CA';

import { routes } from './app.routes';
import { MapAdapter } from './map/map-adapter';
import { LeafletMapAdapter } from './map/leaflet-map.adapter';

registerLocaleData(localeFr);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes, withComponentInputBinding()),
    // Protection CSRF : Angular renvoie le témoin XSRF-TOKEN dans l'en-tête X-XSRF-TOKEN.
    provideHttpClient(withXsrfConfiguration({ cookieName: 'XSRF-TOKEN', headerName: 'X-XSRF-TOKEN' })),
    { provide: LOCALE_ID, useValue: 'fr-CA' },
    // Adaptateur de cartographie : seul endroit à changer pour un autre fournisseur de cartes.
    { provide: MapAdapter, useClass: LeafletMapAdapter }
  ]
};
