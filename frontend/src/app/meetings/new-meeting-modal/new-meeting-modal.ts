import { Component, computed, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { LucideCheck, LucideCopy, LucideX } from '@lucide/angular';

export interface NewMeetingPayload {
	title: string;
	scheduleType: 'now' | 'schedule';
	date: string;
	time: string;
}

@Component({
	selector: 'mf-new-meeting-modal',
	imports: [FormsModule, LucideX, LucideCopy, LucideCheck],
	templateUrl: './new-meeting-modal.html',
	styleUrl: './new-meeting-modal.css'
})
export class NewMeetingModal {
	closeModal = output<void>();
	createMeeting = output<NewMeetingPayload>();

	title = signal('');
	scheduleType = signal<'now' | 'schedule'>('schedule');
	date = signal('2026-12-24');
	time = signal('10:00');
	titleTouched = signal(false);

	createdMeeting = signal<NewMeetingPayload | null>(null);
	generatedCode = signal('');
	linkCopied = signal(false);

	formattedDate = computed(() => {
		const [year = '2026', month = '12', day = '24'] = this.date().split('-');
		return `${day}/${month}/${year}`;
	});

	inviteLink = computed(() => `https://vercel.app{this.generatedCode()}`);

	get isTitleInvalid(): boolean {
		return this.titleTouched() && !this.title().trim();
	}

	onBackdropClick(event: MouseEvent): void {
		if (event.target === event.currentTarget) {
			this.closeModal.emit();
		}
	}

	submitForm(): void {
		this.titleTouched.set(true);
		const trimmedTitle = this.title().trim();
		if (!trimmedTitle) return;

		const payload: NewMeetingPayload = {
			title: trimmedTitle,
			scheduleType: this.scheduleType(),
			date: this.date(),
			time: this.time()
		};

		if (payload.scheduleType === 'now') {
			this.createMeeting.emit(payload);
			return;
		}

		this.generatedCode.set(Math.random().toString(36).substring(2, 8));
		this.createdMeeting.set(payload);
		this.createMeeting.emit(payload);
	}

	copyInviteLink(): void {
		void navigator.clipboard.writeText(this.inviteLink());
		this.linkCopied.set(true);
		setTimeout(() => {
			this.linkCopied.set(false);
		}, 2000);
	}
}
