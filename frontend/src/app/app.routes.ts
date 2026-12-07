import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { AuthService } from './core/auth.service';
import { AdminComponent } from './pages/admin.component';
import { CatalogComponent } from './pages/catalog.component';
import { CreateHikeComponent } from './pages/create-hike.component';
import { HikeDetailComponent } from './pages/hike-detail.component';
import { LoginComponent } from './pages/login.component';
import { MyHikesComponent } from './pages/my-hikes.component';
import { ProfileComponent } from './pages/profile.component';
import { RegisterComponent } from './pages/register.component';

const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.me() ? true : inject(Router).createUrlTree(['/connexion']);
};

const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const roles = route.data['roles'] as string[];
  if (!auth.me()) return inject(Router).createUrlTree(['/connexion']);
  return roles.some((role) => auth.hasRole(role)) ? true : inject(Router).createUrlTree(['/']);
};

export const routes: Routes = [
  { path: '', component: CatalogComponent },
  { path: 'connexion', component: LoginComponent },
  { path: 'inscription', component: RegisterComponent },
  { path: 'randonnees/nouvelle', component: CreateHikeComponent, canActivate: [roleGuard], data: { roles: ['HIKE_LEADER'] } },
  { path: 'randonnees/:id', component: HikeDetailComponent },
  { path: 'profil', component: ProfileComponent, canActivate: [authGuard] },
  { path: 'mes-randonnees', component: MyHikesComponent, canActivate: [roleGuard], data: { roles: ['HIKE_LEADER', 'ADMIN'] } },
  { path: 'administration', component: AdminComponent, canActivate: [roleGuard], data: { roles: ['ADMIN'] } },
  { path: '**', redirectTo: '' }
];
