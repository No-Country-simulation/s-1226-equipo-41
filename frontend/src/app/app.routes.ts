import { type Routes } from '@angular/router';

import { WaitingRoom } from './lobby/waiting-room/waiting-room';

export const routes: Routes = [
	{ path: 'lobby', component: WaitingRoom },
	{ path: '', redirectTo: 'lobby', pathMatch: 'full' }
];
