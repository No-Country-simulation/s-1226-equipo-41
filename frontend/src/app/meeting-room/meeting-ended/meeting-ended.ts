import { Component, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LucideVideo } from '@lucide/angular';

@Component({
	selector: 'mf-meeting-ended',
	imports: [RouterLink, LucideVideo],
	templateUrl: './meeting-ended.html',
	styleUrl: './meeting-ended.css'
})
export class MeetingEnded {
	meetingTitle = signal('Daily del equipo');
	endedByHostMessage = signal('El anfitrión terminó la llamada.');
}
