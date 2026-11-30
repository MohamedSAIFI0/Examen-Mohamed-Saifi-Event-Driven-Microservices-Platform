import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { KeycloakService } from 'keycloak-angular';
import { KeycloakProfile } from 'keycloak-js';

@Component({
  selector: 'app-user-profile',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './profile.html',
  styleUrls: ['./profile.css']
})
export class UserProfile implements OnInit {
  profile?: KeycloakProfile;
  roles: string[] = [];
  tokenParsed: any = null;
  rawToken: string = '';

  constructor(private keycloak: KeycloakService) {}

  async ngOnInit(): Promise<void> {
    if (await this.keycloak.isLoggedIn()) {
      this.profile = await this.keycloak.loadUserProfile();
      this.roles = this.keycloak.getUserRoles(true);
      const kcInstance = this.keycloak.getKeycloakInstance();
      this.tokenParsed = kcInstance.tokenParsed;
      this.rawToken = kcInstance.token || '';
    }
  }

  logout(): void {
    this.keycloak.logout(window.location.origin);
  }
}
