import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { AuthService } from './core/auth.service';
import { BrowseHikesPageComponent } from './pages/browse-hikes.page';
import { TrailsPageComponent } from './pages/trails.page';
import { LoginPageComponent } from './pages/login.page';
import { RegisterPageComponent } from './pages/register.page';
import { ProfilePageComponent } from './pages/profile.page';
import { OrganizerPageComponent } from './pages/organizer.page';
import { AdminPageComponent } from './pages/admin.page';

const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.isLoggedIn() ? true : router.createUrlTree(['/login']);
};

const organizerGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.isOrganizer() ? true : router.createUrlTree(['/hikes']);
};

const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.isAdmin() ? true : router.createUrlTree(['/hikes']);
};

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'hikes' },
  { path: 'hikes', component: BrowseHikesPageComponent },
  { path: 'trails', component: TrailsPageComponent },
  { path: 'login', component: LoginPageComponent },
  { path: 'register', component: RegisterPageComponent },
  { path: 'profile', component: ProfilePageComponent, canActivate: [authGuard] },
  { path: 'organizer', component: OrganizerPageComponent, canActivate: [organizerGuard] },
  { path: 'admin', component: AdminPageComponent, canActivate: [adminGuard] },
  { path: '**', redirectTo: 'hikes' }
];
