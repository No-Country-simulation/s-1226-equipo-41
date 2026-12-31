import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { LucideChevronRight, LucideHistory } from '@lucide/angular';

import { Sidebar } from '../../shared/sidebar/sidebar';

export interface PastMeetingItem {
	id: string;
	title: string;
	dateTime: string;
	role: 'Anfitrión' | 'Participante';
	duration: string;
	participantsCount: number;
}

@Component({
	selector: 'mf-meeting-history',
	imports: [Sidebar, LucideHistory, LucideChevronRight],
	templateUrl: './meeting-history.html',
	styleUrl: './meeting-history.css'
})
export class MeetingHistory {
	private readonly router = inject(Router);

	pastMeetings = signal<PastMeetingItem[]>([
		{
			id: '1',
			title: 'Daily del equipo',
			dateTime: '23/12/2026, 10:00',
			role: 'Anfitrión',
			duration: '45 min',
			participantsCount: 4
		},
		{
			id: '2',
			title: 'Reunión con cliente Acme',
			dateTime: '22/12/2026, 15:30',
			role: 'Anfitrión',
			duration: '1 h 10 min',
			participantsCount: 3
		},
		{
			id: '3',
			title: 'Revisión de diseño',
			dateTime: '21/12/2026, 11:00',
			role: 'Participante',
			duration: '50 min',
			participantsCount: 6
		},
		{
			id: '4',
			title: 'Planificación sprint',
			dateTime: '20/12/2026, 09:00',
			role: 'Anfitrión',
			duration: '1 h 30 min',
			participantsCount: 5
		},
		{
			id: '5',
			title: 'Retro semanal',
			dateTime: '19/12/2026, 17:00',
			role: 'Participante',
			duration: '40 min',
			participantsCount: 5
		}
	]);

	openMeetingDetail(meetingId: string): void {
		void this.router.navigate(['/meetings/history', meetingId]);
	}

	openNewMeeting(): void {
		void this.router.navigate(['/meetings']);
	}
}
