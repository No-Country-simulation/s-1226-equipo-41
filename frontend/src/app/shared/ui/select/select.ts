import { ListKeyManager, type ListKeyManagerOption } from '@angular/cdk/a11y';
import { CdkConnectedOverlay, CdkOverlayOrigin } from '@angular/cdk/overlay';
import { Component, computed, DestroyRef, forwardRef, inject, Injector, input, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { type ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { LucideCheck, LucideChevronDown } from '@lucide/angular';

export interface SelectOption {
	value: string;
	label: string;
}

let nextId = 0;

/**
 * Select-only combobox (https://www.w3.org/WAI/ARIA/apg/patterns/combobox/examples/combobox-select-only/).
 * Focus stays on the combobox and the active option is exposed with aria-activedescendant.
 * A div instead of a button: a button would also fire a click on Enter/Space and reopen the list.
 */
@Component({
	selector: 'mf-select',
	imports: [CdkOverlayOrigin, CdkConnectedOverlay, LucideChevronDown, LucideCheck],
	providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => Select), multi: true }],
	host: { class: 'block' },
	template: `
		<div
			#origin="cdkOverlayOrigin"
			cdkOverlayOrigin
			class="flex w-full cursor-default items-center gap-2 rounded-md border border-input bg-background px-3 py-1.25 select-none focus-visible:border-primary focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none aria-disabled:cursor-not-allowed aria-disabled:opacity-50"
			role="combobox"
			aria-haspopup="listbox"
			[tabindex]="disabled() ? -1 : 0"
			[attr.aria-label]="label()"
			[attr.aria-expanded]="isOpen()"
			[attr.aria-controls]="isOpen() ? listboxId : null"
			[attr.aria-activedescendant]="isOpen() && activeIndex() !== null ? optionId(activeIndex()!) : null"
			[attr.aria-disabled]="disabled() || null"
			(click)="toggle()"
			(keydown)="onKeydown($event)"
			(blur)="onBlur()"
		>
			<ng-content select="[mfSelectIcon]" />
			<span class="flex-1 truncate" [class.text-muted-foreground]="!selectedOption()">
				{{ selectedOption()?.label ?? placeholder() }}
			</span>
			<svg class="shrink-0 text-muted-foreground" lucideChevronDown [size]="16"></svg>
		</div>

		<ng-template
			cdkConnectedOverlay
			[cdkConnectedOverlayOrigin]="origin"
			[cdkConnectedOverlayOpen]="isOpen()"
			[cdkConnectedOverlayMatchWidth]="true"
			[cdkConnectedOverlayOffsetY]="4"
			(detach)="close()"
		>
			<!-- preventDefault keeps the focus on the combobox while clicking an option. -->
			<ul
				class="max-h-60 w-full overflow-y-auto rounded-md border border-border bg-background p-1 shadow-dialog"
				role="listbox"
				tabindex="-1"
				[id]="listboxId"
				[attr.aria-label]="label()"
				(mousedown)="$event.preventDefault()"
			>
				@for (option of options(); track option.value; let i = $index) {
					<!-- The combobox owns focus and keyboard: options must not be focusable. -->
					<!-- eslint-disable-next-line @angular-eslint/template/click-events-have-key-events, @angular-eslint/template/interactive-supports-focus -->
					<li
						class="flex cursor-default items-center gap-2 rounded-sm px-2 py-1.5"
						[class.bg-muted]="i === activeIndex()"
						role="option"
						[id]="optionId(i)"
						[attr.aria-selected]="option.value === value()"
						(click)="select(option)"
						(mouseenter)="keyManager.setActiveItem(i)"
					>
						<span class="flex-1 truncate">{{ option.label }}</span>
						@if (option.value === value()) {
							<svg class="shrink-0" lucideCheck [size]="16"></svg>
						}
					</li>
				}
			</ul>
		</ng-template>
	`
})
export class Select implements ControlValueAccessor {
	readonly label = input.required<string>();
	readonly options = input.required<SelectOption[]>();
	readonly placeholder = input('Seleccionar');

	protected readonly listboxId = `mf-select-${nextId++}`;
	protected readonly value = signal<string | null>(null);
	protected readonly disabled = signal(false);
	protected readonly isOpen = signal(false);
	protected readonly selectedOption = computed(() => this.options().find(o => o.value === this.value()));

	protected readonly keyManager = new ListKeyManager<SelectOption & ListKeyManagerOption>(
		this.options,
		inject(Injector)
	)
		.withVerticalOrientation()
		.withHomeAndEnd();
	protected readonly activeIndex = toSignal(this.keyManager.change, { initialValue: null });

	private onChange: (value: string) => void = () => undefined;
	private onTouched: () => void = () => undefined;

	constructor() {
		inject(DestroyRef).onDestroy(() => this.keyManager.destroy());
	}

	writeValue(value: string | null): void {
		this.value.set(value);
	}

	registerOnChange(fn: (value: string) => void): void {
		this.onChange = fn;
	}

	registerOnTouched(fn: () => void): void {
		this.onTouched = fn;
	}

	setDisabledState(isDisabled: boolean): void {
		this.disabled.set(isDisabled);
		if (isDisabled) this.close();
	}

	protected optionId(index: number): string {
		return `${this.listboxId}-option-${index}`;
	}

	protected toggle(): void {
		if (this.isOpen()) this.close();
		else this.open();
	}

	protected close(): void {
		this.isOpen.set(false);
	}

	protected select(option: SelectOption): void {
		this.value.set(option.value);
		this.onChange(option.value);
		this.close();
	}

	protected onBlur(): void {
		this.close();
		this.onTouched();
	}

	protected onKeydown(event: KeyboardEvent): void {
		if (!this.isOpen()) {
			if (['ArrowDown', 'ArrowUp', 'Enter', ' '].includes(event.key)) {
				event.preventDefault();
				this.open();
			}
			return;
		}

		switch (event.key) {
			case 'Escape':
				event.preventDefault();
				this.close();
				return;
			case 'Tab':
				this.close();
				return;
			case 'Enter':
			case ' ': {
				event.preventDefault();
				const active = this.keyManager.activeItem;
				if (active) this.select(active);
				return;
			}
			default:
				this.keyManager.onKeydown(event);
		}
	}

	private open(): void {
		if (this.disabled() || this.options().length === 0) return;
		const selectedIndex = this.options().findIndex(o => o.value === this.value());
		this.keyManager.setActiveItem(Math.max(selectedIndex, 0));
		this.isOpen.set(true);
	}
}
