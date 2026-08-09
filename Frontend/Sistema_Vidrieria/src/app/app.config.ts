import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';

import { provideNativeDateAdapter, MAT_DATE_FORMATS, MAT_DATE_LOCALE } from '@angular/material/core';

import { routes } from './app.routes';
import { MY_DATE_FORMATS } from './shared/extra/my-date-format';
import localePe from '@angular/common/locales/es-PE';

import { registerLocaleData } from '@angular/common';
registerLocaleData(localePe);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(),
    {
      provide: LOCALE_ID,
      useValue: 'es-PE'
    },
    {
    provide: MAT_DATE_LOCALE,
    useValue: 'es-PE'
    },
    provideNativeDateAdapter(), 
    {
      provide: MAT_DATE_FORMATS,
      useValue: MY_DATE_FORMATS      
    }
  ]
};
