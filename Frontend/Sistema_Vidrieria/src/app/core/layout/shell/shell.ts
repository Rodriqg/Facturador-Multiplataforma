import { Component, inject } from '@angular/core';
import { MatSidenavContainer, MatSidenavModule, MatSidenav } from '@angular/material/sidenav';
import { RouterOutlet, RouterLink } from '@angular/router';
import { MatIcon } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { BreakpointObserver } from '@angular/cdk/layout';
import { Observable, map, shareReplay } from 'rxjs';
import { AsyncPipe } from '@angular/common';


@Component({
  selector: 'app-shell',
  imports: [ 
    MatSidenavContainer, MatSidenavModule, MatSidenav, 
    MatButtonModule, 
    MatIcon, 
    RouterOutlet, RouterLink,
    AsyncPipe ],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell {

  private breakpointObserver = inject(BreakpointObserver);

  isHandset$: Observable<boolean> = this.breakpointObserver.observe('(max-width: 980px)').pipe(
    map(result => result.matches),
    shareReplay()
  );
}
