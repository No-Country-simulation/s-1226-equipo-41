import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { LucideCalendar, LucideCheck, LucideLink, LucidePencil } from '@lucide/angular';

import { Sidebar } from '../../shared/sidebar/sidebar';

interface ScheduledMeeting {
	id: string;
	day: string;
	month: string;
	title: string;
	time: string;
	code: string;
}

@Component({
	selector: 'mf-meeting-list',
	imports: [FormsModule, Sidebar, LucideCalendar, LucidePencil, LucideLink, LucideCheck],
	templateUrl: './meeting-list.html',
	styleUrl: './meeting-list.css'
})
export class MeetingList {
	joinCode = signal('');
	copiedMeetingId = signal<string | null>(null);

	upcomingMeetings = signal<ScheduledMeeting[]>([
		{
			id: '1',
			day: '24',
			month: 'dic',
			title: 'Daily del equipo',
			time: '10:00',
			code: 'daily-eq'
		},
		{
			id: '2',
			day: '26',
			month: 'dic',
			title: 'Reunión con cliente Acme',
			time: '15:30',
			code: 'acme-26'
		},
		{
			id: '3',
			day: '29',
			month: 'dic',
			title: 'Planificación sprint',
			time: '09:00',
			code: 'sprint-29'
		}
	]);

	joinByCode(): void {
		const code = this.joinCode().trim();
		if (!code) return;
		// TODO: Navigate to lobby with meeting code
	}

	openNewMeetingModal(): void {
		// TODO: Open schedule meeting modal
	}

	editMeeting(meeting: ScheduledMeeting): void {
		if (!meeting.id) return;
		// TODO: Open edit meeting modal
	}

	copyMeetingLink(meeting: ScheduledMeeting): void {
		const url = `${window.location.origin}/lobby/${meeting.code}`;
		void navigator.clipboard.writeText(url);
		this.copiedMeetingId.set(meeting.id);
		setTimeout(() => {
			if (this.copiedMeetingId() === meeting.id) {
				this.copiedMeetingId.set(null);
			}
		}, 2000);
	}

	startMeeting(meeting: ScheduledMeeting): void {
		if (!meeting.id) return;
		// TODO: Start meeting and navigate to meeting room
	}
}
