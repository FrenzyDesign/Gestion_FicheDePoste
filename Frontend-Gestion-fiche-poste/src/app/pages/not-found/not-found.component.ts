import { Component } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { LottieComponent, AnimationOptions } from 'ngx-lottie';

@Component({
  selector: 'app-not-found',
  standalone: true,
  imports: [CommonModule, LottieComponent],
  templateUrl: './not-found.component.html',
  styleUrls: ['./not-found.component.css']
})
export class NotFoundComponent {

  lottieOptions: AnimationOptions = {
    path: 'assets/animations/404_BHS.json',
    loop: true,
    autoplay: true,
  };

  constructor(private router: Router) {}

  retourAccueil(): void { this.router.navigate(['/dashboard']); }
  retourLogin():   void { this.router.navigate(['/login']); }
}