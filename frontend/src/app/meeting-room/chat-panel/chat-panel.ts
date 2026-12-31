import { Component, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { LucideSend, LucideX } from '@lucide/angular';

export interface ChatMessage {
	id: string;
	senderName: string;
	time: string;
	text: string;
}

@Component({
	selector: 'mf-chat-panel',
	imports: [FormsModule, LucideX, LucideSend],
	templateUrl: './chat-panel.html',
	styleUrl: './chat-panel.css'
})
export class ChatPanel {
	messages = input.required<ChatMessage[]>();

	closePanel = output<void>();
	sendMessage = output<string>();

	draftText = signal('');

	submitMessage(): void {
		const text = this.draftText().trim();
		if (!text) return;
		this.sendMessage.emit(text);
		this.draftText.set('');
	}
}
