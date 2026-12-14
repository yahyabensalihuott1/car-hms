import { Component, input, output } from '@angular/core';

/** Fenêtre de confirmation (récapitulatif avant une action). */
@Component({
  selector: 'app-confirm-dialog',
  template: `
    <div class="overlay" (click)="cancel.emit()">
      <div class="dialog" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
        <h2>{{ title() }}</h2>
        <ng-content />
        <div class="actions">
          <button class="secondary" type="button" (click)="cancel.emit()">Annuler</button>
          <button type="button" [class.danger]="danger()" [disabled]="busy() || disabled()" (click)="confirm.emit()">{{ confirmLabel() }}</button>
        </div>
      </div>
    </div>
  `
})
export class ConfirmDialogComponent {
  readonly title = input.required<string>();
  readonly confirmLabel = input('Confirmer');
  readonly danger = input(false);
  readonly busy = input(false);
  readonly disabled = input(false);
  readonly confirm = output<void>();
  readonly cancel = output<void>();
}
