import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { LucideArrowLeft } from '@lucide/angular';

import { Sidebar } from '../../shared/sidebar/sidebar';

interface ParticipantAttendance {
	id: string;
	initials: string;
	name: string;
	isGuest?: boolean;
	avatarColorClass: string;
	role: 'Anfitrión' | 'Participante' | null;
	joinedAt: string;
	leftAt: string;
	status: 'Participó' | 'Rechazado';
}

@Component({
	selector: 'mf-meeting-detail',
	imports: [RouterLink, Sidebar, LucideArrowLeft],
	templateUrl: './meeting-detail.html',
	styleUrl: './meeting-detail.css'
})
export class MeetingDetail {
	private readonly router = inject(Router);

	meetingTitle = signal('Daily del equipo');
	date = signal('23/12/2026');
	schedule = signal('10:00 – 10:45');
	duration = signal('45 min');
	roomCode = signal('a1b2c3');

	attendees = signal<ParticipantAttendance[]>([
		{
			id: '1',
			initials: 'AG',
			name: 'Ana García',
			avatarColorClass: 'bg-avatar-blue text-primary-foreground',
			role: 'Anfitrión',
			joinedAt: '10:00',
			leftAt: '10:45',
			status: 'Participó'
		},
		{
			id: '2',
			initials: 'LP',
			name: 'Luis Pérez',
			avatarColorClass: 'bg-avatar-emerald text-primary-foreground',
			role: 'Participante',
			joinedAt: '10:01',
			leftAt: '10:45',
			status: 'Participó'
		},
		{
			id: '3',
			initials: 'CR',
			name: 'Carla Ruiz',
			isGuest: true,
			avatarColorClass: 'bg-avatar-violet text-primary-foreground',
			role: 'Participante',
			joinedAt: '10:02',
			leftAt: '10:40',
			status: 'Participó'
		},
		{
			id: '4',
			initials: 'PD',
			name: 'Pedro Díaz',
			isGuest: true,
			avatarColorClass: 'bg-avatar-amber text-primary-foreground',
			role: 'Participante',
			joinedAt: '10:05',
			leftAt: '10:45',
			status: 'Participó'
		},
		{
			id: '5',
			initials: 'JO',
			name: 'Jorge',
			isGuest: true,
			avatarColorClass: 'bg-muted text-secondary-foreground',
			role: null,
			joinedAt: '—',
			leftAt: '—',
			status: 'Rechazado'
		}
	]);

	openNewMeeting(): void {
		void this.router.navigate(['/meetings']);
	}
}
