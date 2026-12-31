import { type Routes } from '@angular/router';

import { MeetingEnded } from './meeting-room/meeting-ended/meeting-ended';

export const routes: Routes = [
	{ path: 'meeting-ended', component: MeetingEnded },
	{ path: '', redirectTo: 'meeting-ended', pathMatch: 'full' }
];
