import { Component, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { LucideX } from '@lucide/angular';

export interface NewMeetingPayload {
	title: string;
	scheduleType: 'now' | 'schedule';
	date: string;
	time: string;
}

@Component({
	selector: 'mf-new-meeting-modal',
	imports: [FormsModule, LucideX],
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

		this.createMeeting.emit({
			title: trimmedTitle,
			scheduleType: this.scheduleType(),
			date: this.date(),
			time: this.time()
		});
	}
}
