import { Component } from '@angular/core';
import { type ComponentFixture, TestBed } from '@angular/core/testing';
import { FormControl, ReactiveFormsModule } from '@angular/forms';

import { pressKey } from '../testing/keyboard';
import { Select, type SelectOption } from './select';

@Component({
	imports: [Select, ReactiveFormsModule],
	template: `<mf-select label="Micrófono" placeholder="Elegí un micrófono" [options]="devices" [formControl]="mic" />`
})
class Host {
	readonly devices: SelectOption[] = [
		{ value: 'default', label: 'Predeterminado' },
		{ value: 'usb', label: 'Micrófono USB' },
		{ value: 'headset', label: 'Auriculares' }
	];
	readonly mic = new FormControl<string | null>('usb');
}

describe('Select', () => {
	let fixture: ComponentFixture<Host>;
	let host: Host;
	let combobox: HTMLElement;

	beforeEach(async () => {
		fixture = TestBed.createComponent(Host);
		host = fixture.componentInstance;
		await fixture.whenStable();
		combobox = fixture.nativeElement.querySelector('[role="combobox"]');
	});

	const listbox = () => document.querySelector<HTMLElement>('[role="listbox"]');
	const options = () => [...document.querySelectorAll<HTMLElement>('[role="option"]')];
	const activeOption = () => document.getElementById(combobox.getAttribute('aria-activedescendant') ?? '');

	async function press(key: string) {
		const event = pressKey(combobox, key);
		await fixture.whenStable();
		return event;
	}

	async function click(element: HTMLElement) {
		element.click();
		await fixture.whenStable();
	}

	it('shows the label of the selected option', () => {
		expect(combobox.textContent?.trim()).toBe('Micrófono USB');
		expect(combobox.getAttribute('aria-label')).toBe('Micrófono');
	});

	it('shows the placeholder when nothing is selected', async () => {
		host.mic.setValue(null);
		await fixture.whenStable();

		expect(combobox.textContent?.trim()).toBe('Elegí un micrófono');
	});

	it('opens the list on click and points the combobox to it', async () => {
		await click(combobox);

		expect(combobox.getAttribute('aria-expanded')).toBe('true');
		expect(combobox.getAttribute('aria-controls')).toBe(listbox()?.id);
		expect(options().map(o => o.textContent?.trim())).toEqual(['Predeterminado', 'Micrófono USB', 'Auriculares']);
		expect(options().map(o => o.getAttribute('aria-selected'))).toEqual(['false', 'true', 'false']);
	});

	it('selects an option on click and closes the list', async () => {
		await click(combobox);
		await click(options()[2]);

		expect(host.mic.value).toBe('headset');
		expect(listbox()).toBeNull();
		expect(combobox.getAttribute('aria-expanded')).toBe('false');
	});

	it('starts on the selected option and moves with the arrow keys', async () => {
		await press('ArrowDown');
		expect(activeOption()?.textContent?.trim()).toBe('Micrófono USB');

		await press('ArrowDown');
		expect(activeOption()?.textContent?.trim()).toBe('Auriculares');

		await press('Home');
		expect(activeOption()?.textContent?.trim()).toBe('Predeterminado');
	});

	it('selects the active option with Enter', async () => {
		await press('Enter');
		await press('ArrowUp');
		const event = await press('Enter');

		expect(host.mic.value).toBe('default');
		expect(listbox()).toBeNull();
		expect(event.defaultPrevented).toBe(true);
	});

	it('closes on Escape without changing the value', async () => {
		await press('ArrowDown');
		await press('ArrowDown');
		await press('Escape');

		expect(listbox()).toBeNull();
		expect(host.mic.value).toBe('usb');
	});

	it('closes and marks the control as touched when the focus leaves', async () => {
		await click(combobox);

		combobox.dispatchEvent(new Event('blur'));
		await fixture.whenStable();

		expect(listbox()).toBeNull();
		expect(host.mic.touched).toBe(true);
	});

	it('cannot be opened or focused while disabled', async () => {
		host.mic.disable();
		await fixture.whenStable();

		await click(combobox);
		await press('ArrowDown');

		expect(listbox()).toBeNull();
		expect(combobox.tabIndex).toBe(-1);
		expect(combobox.getAttribute('aria-disabled')).toBe('true');
	});
});
