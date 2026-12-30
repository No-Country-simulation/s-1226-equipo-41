import { Component, input, type OnInit, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { LucideX } from '@lucide/angular';

export interface EditableMeetingData {
	id: string;
	title: string;
	date: string;
	time: string;
}

@Component({
	selector: 'mf-edit-meeting-modal',
	imports: [FormsModule, LucideX],
	templateUrl: './edit-meeting-modal.html',
	styleUrl: './edit-meeting-modal.css'
})
export class EditMeetingModal implements OnInit {
	meeting = input.required<EditableMeetingData>();

	closeModal = output<void>();
	saveChanges = output<EditableMeetingData>();

	title = signal('');
	date = signal('');
	time = signal('');
	titleTouched = signal(false);

	ngOnInit(): void {
		const current = this.meeting();
		this.title.set(current.title);
		this.date.set(current.date);
		this.time.set(current.time);
	}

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

		this.saveChanges.emit({
			id: this.meeting().id,
			title: trimmedTitle,
			date: this.date(),
			time: this.time()
		});
	}
}
