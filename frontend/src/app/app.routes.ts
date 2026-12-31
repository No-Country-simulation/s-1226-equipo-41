import { type Routes } from '@angular/router';

import { MeetingDetail } from './meetings/meeting-detail/meeting-detail';
import { MeetingHistory } from './meetings/meeting-history/meeting-history';
import { MeetingList } from './meetings/meeting-list/meeting-list';

export const routes: Routes = [
	{ path: 'meetings', component: MeetingList },
	{ path: 'meetings/history', component: MeetingHistory },
	{ path: 'meetings/history/:id', component: MeetingDetail },
	{ path: '', redirectTo: 'meetings/history', pathMatch: 'full' }
];
