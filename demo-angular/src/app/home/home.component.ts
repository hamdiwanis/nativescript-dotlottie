import { Component, ElementRef, NO_ERRORS_SCHEMA, ViewChild, signal } from '@angular/core';
import { NativeScriptCommonModule } from '@nativescript/angular';
import type { EventData } from '@nativescript/core';
import type { DotLottie } from 'nativescript-dotlottie';

@Component({
  selector: 'Home',
  templateUrl: './home.component.html',
  imports: [NativeScriptCommonModule],
  schemas: [NO_ERRORS_SCHEMA],
})
export class HomeComponent {
  @ViewChild('themed') themed!: ElementRef<DotLottie>;
  @ViewChild('stars') stars!: ElementRef<DotLottie>;

  themes = signal<string[]>([]);
  activeTheme = signal('none');
  transition = signal('—');

  onThemedLoad(args: EventData) {
    const player = args.object as DotLottie;
    this.themes.set(player.manifest?.themes?.map((t) => t.id) ?? []);
  }

  setTheme(id: string) {
    this.themed.nativeElement.setTheme(id);
    this.activeTheme.set(this.themed.nativeElement.activeThemeId || id);
  }

  rate(value: number) {
    this.stars.nativeElement.stateMachineSetNumericInput('rating', value);
  }

  onTransition(args: EventData & { previousState: string; newState: string }) {
    this.transition.set(`${args.previousState} → ${args.newState}`);
  }
}
