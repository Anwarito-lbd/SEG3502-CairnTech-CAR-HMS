import { APP_INITIALIZER, ApplicationConfig } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { routes } from './app.routes';
import { AuthService } from './core/auth.service';
import { trailMapProvider } from './map/trail-map.component';

function loadSession(auth: AuthService) {
  return () => firstValueFrom(auth.load());
}

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes),
    provideHttpClient(withInterceptors([
      (req, next) => next(req.clone({ withCredentials: true }))
    ])),
    trailMapProvider,
    { provide: APP_INITIALIZER, useFactory: loadSession, deps: [AuthService], multi: true }
  ]
};
