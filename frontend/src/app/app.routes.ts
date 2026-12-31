import { type Routes } from '@angular/router';

import { MeetingRoom } from './meeting-room/meeting-room/meeting-room';

export const routes: Routes = [
	{ path: 'room', component: MeetingRoom },
	{ path: '', redirectTo: 'room', pathMatch: 'full' }
];
