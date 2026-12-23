import { DialogRef } from '@angular/cdk/dialog';
import { Component, inject, input } from '@angular/core';
import { LucideX } from '@lucide/angular';

import { DIALOG_TITLE_ID } from './dialog.service';

/** Layout for components opened with DialogService. Put the buttons in an element marked `mfDialogActions`. */
@Component({
	selector: 'mf-dialog',
	imports: [LucideX],
	host: {
		class:
			'relative flex w-100 max-w-[calc(100vw-2rem)] flex-col gap-5 rounded-lg border border-border bg-background p-6 shadow-dialog'
	},
	template: `
		<header class="flex flex-col gap-1 pr-8">
			<h2 class="text-lg font-semibold" [id]="titleId">{{ heading() }}</h2>
			@if (description()) {
				<p class="text-muted-foreground">{{ description() }}</p>
			}
		</header>
		<ng-content />
		<footer class="flex justify-end gap-2 empty:hidden"><ng-content select="[mfDialogActions]" /></footer>
		<!-- Last in the DOM so the initial focus lands on the content, not on the close button. -->
		<button
			type="button"
			class="absolute top-5 right-5 inline-flex size-8 items-center justify-center rounded-md text-muted-foreground hover:bg-muted hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
			aria-label="Cerrar"
			(click)="dialogRef.close()"
		>
			<svg lucideX [size]="16"></svg>
		</button>
	`
})
export class Dialog {
	readonly heading = input.required<string>();
	readonly description = input<string>();

	protected readonly titleId = inject(DIALOG_TITLE_ID);
	protected readonly dialogRef = inject(DialogRef);
}
