import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { LucideCalendar, LucideCheck, LucideLink, LucidePencil, LucidePlus } from '@lucide/angular';

import { Sidebar } from '../../shared/sidebar/sidebar';
import { type EditableMeetingData, EditMeetingModal } from '../edit-meeting-modal/edit-meeting-modal';
import { NewMeetingModal, type NewMeetingPayload } from '../new-meeting-modal/new-meeting-modal';

interface ScheduledMeeting {
	id: string;
	day: string;
	month: string;
	fullDate: string;
	title: string;
	time: string;
	code: string;
}

const MONTHS_SHORT = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];

@Component({
	selector: 'mf-meeting-list',
	imports: [
		FormsModule,
		Sidebar,
		NewMeetingModal,
		EditMeetingModal,
		LucideCalendar,
		LucidePencil,
		LucideLink,
		LucideCheck,
		LucidePlus
	],
	templateUrl: './meeting-list.html',
	styleUrl: './meeting-list.css'
})
export class MeetingList {
	joinCode = signal('');
	copiedMeetingId = signal<string | null>(null);
	isNewMeetingModalOpen = signal(false);
	editingMeeting = signal<EditableMeetingData | null>(null);

	upcomingMeetings = signal<ScheduledMeeting[]>([
		{
			id: '1',
			day: '24',
			month: 'dic',
			fullDate: '2026-12-24',
			title: 'Daily del equipo',
			time: '10:00',
			code: 'daily-eq'
		},
		{
			id: '2',
			day: '26',
			month: 'dic',
			fullDate: '2026-12-26',
			title: 'Reunión con cliente Acme',
			time: '15:30',
			code: 'acme-26'
		},
		{
			id: '3',
			day: '29',
			month: 'dic',
			fullDate: '2026-12-29',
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
			fullDate: payload.date,
			title: payload.title,
			time: payload.time,
			code: Math.random().toString(36).substring(2, 8)
		};

		this.upcomingMeetings.update(list => [newItem, ...list]);
	}

	editMeeting(meeting: ScheduledMeeting): void {
		this.editingMeeting.set({
			id: meeting.id,
			title: meeting.title,
			date: meeting.fullDate,
			time: meeting.time
		});
	}

	closeEditMeetingModal(): void {
		this.editingMeeting.set(null);
	}

	handleSaveMeetingChanges(updated: EditableMeetingData): void {
		const [, monthPart = '01', dayPart = '01'] = updated.date.split('-');
		const monthIndex = Math.max(0, Math.min(11, Number(monthPart) - 1));

		this.upcomingMeetings.update(list =>
			list.map(item =>
				item.id === updated.id
					? {
							...item,
							title: updated.title,
							day: String(Number(dayPart)),
							month: MONTHS_SHORT[monthIndex],
							fullDate: updated.date,
							time: updated.time
						}
					: item
			)
		);
		this.closeEditMeetingModal();
	}

	copyMeetingLink(meeting: ScheduledMeeting): void {
		const url = `${window.location.origin}/m/${meeting.code}`;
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
