import { Component, forwardRef, signal } from '@angular/core';
import { type ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { LucideCheck } from '@lucide/angular';

/** The projected content is the label. */
@Component({
	selector: 'mf-checkbox',
	imports: [LucideCheck],
	providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => Checkbox), multi: true }],
	host: { class: 'inline-flex' },
	template: `
		<label class="inline-flex items-center gap-2 has-disabled:cursor-not-allowed has-disabled:opacity-50">
			<span class="relative flex size-4 shrink-0">
				<input
					class="peer size-4 appearance-none rounded-sm border border-input bg-background transition-colors checked:border-primary checked:bg-primary hover:border-muted-foreground checked:hover:border-primary-hover checked:hover:bg-primary-hover focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none disabled:pointer-events-none"
					type="checkbox"
					[checked]="checked()"
					[disabled]="disabled()"
					(change)="toggle($event)"
					(blur)="onTouched()"
				/>
				<svg
					class="pointer-events-none absolute inset-0 m-auto hidden text-primary-foreground peer-checked:block"
					lucideCheck
					[size]="12"
					[strokeWidth]="3"
				></svg>
			</span>
			<ng-content />
		</label>
	`
})
export class Checkbox implements ControlValueAccessor {
	protected readonly checked = signal(false);
	protected readonly disabled = signal(false);

	private onChange: (checked: boolean) => void = () => undefined;
	protected onTouched: () => void = () => undefined;

	writeValue(checked: boolean | null): void {
		this.checked.set(checked ?? false);
	}

	registerOnChange(fn: (checked: boolean) => void): void {
		this.onChange = fn;
	}

	registerOnTouched(fn: () => void): void {
		this.onTouched = fn;
	}

	setDisabledState(isDisabled: boolean): void {
		this.disabled.set(isDisabled);
	}

	protected toggle(event: Event): void {
		const checked = (event.target as HTMLInputElement).checked;
		this.checked.set(checked);
		this.onChange(checked);
	}
}
