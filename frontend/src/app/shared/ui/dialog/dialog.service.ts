import { Dialog as CdkDialog, type DialogConfig, type DialogRef } from '@angular/cdk/dialog';
import { type ComponentType } from '@angular/cdk/portal';
import { inject, Injectable, InjectionToken } from '@angular/core';

export const DIALOG_TITLE_ID = new InjectionToken<string>('DIALOG_TITLE_ID');

let nextTitleId = 0;

@Injectable({ providedIn: 'root' })
export class DialogService {
	private readonly cdkDialog = inject(CdkDialog);

	open<R = unknown, D = unknown, C = unknown>(
		component: ComponentType<C>,
		config: Omit<DialogConfig<D, DialogRef<R, C>>, 'providers' | 'ariaLabelledBy'> = {}
	): DialogRef<R, C> {
		const titleId = `mf-dialog-title-${nextTitleId++}`;
		return this.cdkDialog.open<R, D, C>(component, {
			backdropClass: 'bg-overlay/50',
			ariaModal: true,
			...config,
			ariaLabelledBy: titleId,
			providers: [{ provide: DIALOG_TITLE_ID, useValue: titleId }]
		});
	}
}
