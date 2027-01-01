import { type Routes } from '@angular/router';

import { ForgotPassword } from './auth/forgot-password/forgot-password';

export const routes: Routes = [
	{ path: 'forgot-password', component: ForgotPassword },
	{ path: '', redirectTo: 'forgot-password', pathMatch: 'full' }
];
