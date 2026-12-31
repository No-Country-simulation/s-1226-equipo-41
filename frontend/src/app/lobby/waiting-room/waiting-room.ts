import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
	LucideCheck,
	LucideCopy,
	LucideLoaderCircle,
	LucideMic,
	LucideMicOff,
	LucideSwitchCamera,
	LucideVideo,
	LucideVideoOff
} from '@lucide/angular';

export type LobbyState = 'guest' | 'authenticated' | 'host' | 'waiting' | 'rejected' | 'not-started';

@Component({
	selector: 'mf-waiting-room',
	imports: [
		FormsModule,
		RouterLink,
		LucideVideo,
		LucideVideoOff,
		LucideMic,
		LucideMicOff,
		LucideSwitchCamera,
		LucideCopy,
		LucideCheck,
		LucideLoaderCircle
	],
	templateUrl: './waiting-room.html',
	styleUrl: './waiting-room.css'
})
export class WaitingRoom {
	lobbyState = signal<LobbyState>('guest');
	meetingTitle = signal('Daily del equipo');
	scheduledDateTime = signal('24/12/2026, 10:00');
	inviteLink = signal('https://vercel.app');

	userName = signal('Luis Pérez');
	userInitials = signal('LP');
	guestName = signal('');

	isMicOn = signal(true);
	isCameraOn = signal(true);
	selectedMic = signal('Micrófono predeterminado');
	selectedCamera = signal('Cámara integrada');
	linkCopied = signal(false);

	toggleMic(): void {
		this.isMicOn.update(on => !on);
	}

	toggleCamera(): void {
		this.isCameraOn.update(on => !on);
	}

	switchCamera(): void {
		this.selectedCamera.update(current => (current === 'Cámara integrada' ? 'Cámara frontal' : 'Cámara integrada'));
	}

	copyInviteLink(): void {
		void navigator.clipboard.writeText(this.inviteLink());
		this.linkCopied.set(true);
		setTimeout(() => {
			this.linkCopied.set(false);
		}, 2000);
	}

	requestJoin(): void {
		if (this.lobbyState() === 'guest' && !this.guestName().trim()) return;
		this.lobbyState.set('waiting');
		// TODO: Send join request via WebSocket
	}

	startMeetingAsHost(): void {
		// TODO: Start LiveKit session and navigate to /room
	}
}
