import { InteractivityChecker } from '@angular/cdk/a11y';
import { Dialog as CdkDialog, DialogRef } from '@angular/cdk/dialog';
import { ApplicationRef, Component, inject } from '@angular/core';
import { TestBed } from '@angular/core/testing';

import { pressKey } from '../testing/keyboard';
import { Dialog } from './dialog';
import { DialogService } from './dialog.service';

@Component({
	imports: [Dialog],
	template: `
		<mf-dialog heading="Nueva reunión" description="Completá los datos.">
			<input aria-label="Título" />
			<div mfDialogActions>
				<button type="button" (click)="dialogRef.close('created')">Crear</button>
			</div>
		</mf-dialog>
	`
})
class NewMeetingDialog {
	readonly dialogRef = inject(DialogRef);
}

describe('Dialog', () => {
	let dialogService: DialogService;

	beforeEach(() => {
		dialogService = TestBed.inject(DialogService);
	});

	afterEach(() => {
		TestBed.inject(CdkDialog).closeAll();
		vi.restoreAllMocks();
	});

	async function openDialog() {
		const ref = dialogService.open<string>(NewMeetingDialog);
		await TestBed.inject(ApplicationRef).whenStable();
		const closedWith: (string | undefined)[] = [];
		ref.closed.subscribe(result => closedWith.push(result));
		return { ref, closedWith, container: document.querySelector<HTMLElement>('[role="dialog"]')! };
	}

	it('labels the dialog with its heading', async () => {
		const { container } = await openDialog();

		const labelledBy = container.getAttribute('aria-labelledby')!;
		expect(document.getElementById(labelledBy)?.textContent).toBe('Nueva reunión');
		expect(container.getAttribute('aria-modal')).toBe('true');
	});

	it('moves the focus to the first field of the content', async () => {
		// jsdom has no layout, so the CDK would treat every element as hidden and skip it.
		vi.spyOn(InteractivityChecker.prototype, 'isVisible').mockReturnValue(true);

		await openDialog();

		expect(document.activeElement?.getAttribute('aria-label')).toBe('Título');
	});

	it('closes without a result from the close button', async () => {
		const { container, closedWith } = await openDialog();

		container.querySelector<HTMLButtonElement>('button[aria-label="Cerrar"]')!.click();

		expect(closedWith).toEqual([undefined]);
		expect(document.querySelector('[role="dialog"]')).toBeNull();
	});

	it('closes on Escape', async () => {
		const { container, closedWith } = await openDialog();

		pressKey(container, 'Escape');

		expect(closedWith).toEqual([undefined]);
	});

	it('returns the result the content closes with', async () => {
		const { container, closedWith } = await openDialog();

		const createButton = [...container.querySelectorAll('button')].find(b => b.textContent === 'Crear')!;
		createButton.click();

		expect(closedWith).toEqual(['created']);
	});

	it('gives each open dialog its own title id', async () => {
		const first = await openDialog();
		const second = dialogService.open(NewMeetingDialog);
		await TestBed.inject(ApplicationRef).whenStable();

		const ids = [...document.querySelectorAll('[role="dialog"]')].map(d => d.getAttribute('aria-labelledby'));
		expect(new Set(ids).size).toBe(2);
		expect(first.ref).not.toBe(second);
	});
});
