import { Component, input, output } from '@angular/core';
import { LucideMicOff, LucideVideoOff, LucideX } from '@lucide/angular';

export interface JoinRequestItem {
	id: string;
	initials: string;
	name: string;
	isGuest: boolean;
}

export interface RoomParticipant {
	id: string;
	initials: string;
	name: string;
	roleLabel?: string;
	isSelf?: boolean;
	avatarColorClass: string;
	isMuted: boolean;
	isCameraOff: boolean;
	isReconnecting?: boolean;
	isPresenting?: boolean;
}

@Component({
	selector: 'mf-participants-panel',
	imports: [LucideX, LucideMicOff, LucideVideoOff],
	templateUrl: './participants-panel.html',
	styleUrl: './participants-panel.css'
})
export class ParticipantsPanel {
	isHost = input.required<boolean>();
	participants = input.required<RoomParticipant[]>();
	joinRequests = input.required<JoinRequestItem[]>();

	closePanel = output<void>();
	approveRequest = output<string>();
	rejectRequest = output<string>();
}
