import { Component, signal } from '@angular/core';
import {
	LucideLoaderCircle,
	LucideMessageSquare,
	LucideMic,
	LucideMicOff,
	LucideMonitorUp,
	LucidePhoneOff,
	LucideUsers,
	LucideVideo,
	LucideVideoOff
} from '@lucide/angular';

import { type ChatMessage, ChatPanel } from '../chat-panel/chat-panel';
import {
	type JoinRequestItem,
	ParticipantsPanel,
	type RoomParticipant
} from '../participants-panel/participants-panel';

@Component({
	selector: 'mf-meeting-room',
	imports: [
		ChatPanel,
		ParticipantsPanel,
		LucideMic,
		LucideMicOff,
		LucideVideo,
		LucideVideoOff,
		LucideMonitorUp,
		LucideMessageSquare,
		LucideUsers,
		LucidePhoneOff,
		LucideLoaderCircle
	],
	templateUrl: './meeting-room.html',
	styleUrl: './meeting-room.css'
})
export class MeetingRoom {
	meetingTitle = signal('Daily del equipo');
	isHost = signal(true);
	isReconnecting = signal(false);
	isMicOn = signal(true);
	isCameraOn = signal(true);
	isScreenSharing = signal(false);
	activeSidePanel = signal<'none' | 'chat' | 'participants'>('participants');

	participants = signal<RoomParticipant[]>([
		{
			id: '1',
			initials: 'AG',
			name: 'Ana García',
			roleLabel: 'Anfitrión',
			isSelf: true,
			avatarColorClass: 'bg-avatar-blue',
			isMuted: false,
			isCameraOff: false
		},
		{
			id: '2',
			initials: 'LP',
			name: 'Luis Pérez',
			avatarColorClass: 'bg-avatar-violet',
			isMuted: true,
			isCameraOff: false
		},
		{
			id: '3',
			initials: 'CR',
			name: 'Carla Ruiz',
			avatarColorClass: 'bg-avatar-emerald',
			isMuted: false,
			isCameraOff: false,
			isReconnecting: true
		},
		{
			id: '4',
			initials: 'PD',
			name: 'Pedro Díaz',
			roleLabel: 'Invitado',
			avatarColorClass: 'bg-avatar-amber',
			isMuted: false,
			isCameraOff: true
		}
	]);

	joinRequests = signal<JoinRequestItem[]>([
		{ id: 'req-1', initials: 'MG', name: 'Marta Gómez', isGuest: false },
		{ id: 'req-2', initials: 'JO', name: 'Jorge', isGuest: true }
	]);

	messages = signal<ChatMessage[]>([
		{ id: 'm1', senderName: 'Ana García', time: '10:01', text: 'Buen día a todos' },
		{ id: 'm2', senderName: 'Luis Pérez', time: '10:02', text: 'Hola, ¿me escuchan bien?' },
		{ id: 'm3', senderName: 'Carla Ruiz', time: '10:02', text: 'Sí, perfecto' },
		{ id: 'm4', senderName: 'Ana García', time: '10:03', text: 'Empecemos con el primer punto' }
	]);

	toggleMic(): void {
		this.isMicOn.update(on => !on);
	}

	toggleCamera(): void {
		this.isCameraOn.update(on => !on);
	}

	toggleScreenShare(): void {
		this.isScreenSharing.update(sharing => !sharing);
		if (this.isScreenSharing()) {
			this.activeSidePanel.set('none');
		}
	}

	toggleSidePanel(panel: 'chat' | 'participants'): void {
		this.activeSidePanel.update(current => (current === panel ? 'none' : panel));
	}

	closeSidePanel(): void {
		this.activeSidePanel.set('none');
	}

	handleSendMessage(text: string): void {
		const newMsg: ChatMessage = {
			id: crypto.randomUUID(),
			senderName: 'Ana García',
			time: '10:05',
			text
		};
		this.messages.update(list => [...list, newMsg]);
	}

	handleApproveRequest(requestId: string): void {
		const request = this.joinRequests().find(r => r.id === requestId);
		if (!request) return;

		this.joinRequests.update(list => list.filter(r => r.id !== requestId));
		this.participants.update(list => [
			...list,
			{
				id: request.id,
				initials: request.initials,
				name: request.name,
				roleLabel: request.isGuest ? 'Invitado' : undefined,
				avatarColorClass: 'bg-avatar-rose',
				isMuted: true,
				isCameraOff: true
			}
		]);
	}

	handleRejectRequest(requestId: string): void {
		this.joinRequests.update(list => list.filter(r => r.id !== requestId));
	}

	leaveOrEndMeeting(): void {
		// TODO: Disconnect from LiveKit room and navigate back
	}
}
