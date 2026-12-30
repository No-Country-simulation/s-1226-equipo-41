import { type Routes } from '@angular/router';

import { ResetPassword } from './auth/reset-password/reset-password';

export const routes: Routes = [
	{ path: 'reset-password', component: ResetPassword },
	{ path: '', redirectTo: 'reset-password', pathMatch: 'full' }
];
