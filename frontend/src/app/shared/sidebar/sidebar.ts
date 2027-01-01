import { Component, output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { LucideCalendar, LucideHistory, LucideLogOut, LucidePlus, LucideVideo } from '@lucide/angular';

@Component({
	selector: 'mf-sidebar',
	imports: [RouterLink, RouterLinkActive, LucideVideo, LucidePlus, LucideCalendar, LucideHistory, LucideLogOut],
	templateUrl: './sidebar.html',
	styleUrl: './sidebar.css'
})
export class Sidebar {
	newMeetingClick = output<void>();

	openNewMeeting(): void {
		this.newMeetingClick.emit();
	}

	logout(): void {
		// TODO: Connect with auth logout service
	}
}
