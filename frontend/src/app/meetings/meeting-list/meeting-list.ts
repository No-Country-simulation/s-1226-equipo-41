import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { LucideCalendar, LucideCheck, LucideLink, LucidePencil } from '@lucide/angular';

import { Sidebar } from '../../shared/sidebar/sidebar';
import { NewMeetingModal, type NewMeetingPayload } from '../new-meeting-modal/new-meeting-modal';

interface ScheduledMeeting {
	id: string;
	day: string;
	month: string;
	title: string;
	time: string;
	code: string;
}

const MONTHS_SHORT = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];

@Component({
	selector: 'mf-meeting-list',
	imports: [FormsModule, Sidebar, NewMeetingModal, LucideCalendar, LucidePencil, LucideLink, LucideCheck],
	templateUrl: './meeting-list.html',
	styleUrl: './meeting-list.css'
})
export class MeetingList {
	joinCode = signal('');
	copiedMeetingId = signal<string | null>(null);
	isNewMeetingModalOpen = signal(false);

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
		this.isNewMeetingModalOpen.set(true);
	}

	closeNewMeetingModal(): void {
		this.isNewMeetingModalOpen.set(false);
	}

	handleCreateMeeting(payload: NewMeetingPayload): void {
		if (payload.scheduleType === 'now') {
			this.closeNewMeetingModal();
			// TODO: Start instant meeting and navigate to meeting room
			return;
		}

		const [, monthPart = '01', dayPart = '01'] = payload.date.split('-');
		const monthIndex = Math.max(0, Math.min(11, Number(monthPart) - 1));

		const newItem: ScheduledMeeting = {
			id: crypto.randomUUID(),
			day: String(Number(dayPart)),
			month: MONTHS_SHORT[monthIndex],
			title: payload.title,
			time: payload.time,
			code: Math.random().toString(36).substring(2, 8)
		};

		this.upcomingMeetings.update(list => [newItem, ...list]);
		this.closeNewMeetingModal();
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
