import { type Routes } from '@angular/router';

import { MeetingList } from './meetings/meeting-list/meeting-list';

export const routes: Routes = [
	{ path: 'meetings', component: MeetingList },
	{ path: '', redirectTo: 'meetings', pathMatch: 'full' }
];
