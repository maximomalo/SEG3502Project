import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

interface User { accountId: string; hikerId: string; email: string; roles: string[]; }
interface Trail { id: string; nom: string; difficulte: string;
  pointDepart: { nom: string; latitude: number; longitude: number }; }
interface Hike { id: string; titre: string; description: string; dateDebut: string;
  dateLimite: string; duree: number; capacite: number; statut: string; sentierId: string;
  nomSentier: string; difficulte: string; organisateurId: string; nomOrganisateur: string;
  placesDisponibles: number; pointDepart?: { nom: string; latitude: number; longitude: number }; }
interface Registration { id: string; hikeId: string; hikeTitle: string; hikeStart: string;
  hikeStatus: string; registrationDeadline: string; status: string; waitingPosition: number | null; }
interface Profile { id: string; name: string; email: string; skillLevel: string; membershipStatus: string; }
interface Certification { number: string; issueDate: string; expirationDate: string; level: string; }
interface Member extends Profile { certifications: Certification[]; }
interface Managed { id: string; title: string; start: string; deadline: string; status: string; trailName: string; }
interface Report { sentierId: string; periodeDebut: string; periodeFin: string;
  nombreRandonnees: number; nombreParticipants: number; nombreAnnulations: number; }

@Component({
  selector: 'app-root', imports: [CommonModule, FormsModule],
  templateUrl: './app.component.html', styleUrl: './app.component.css'
})
export class App implements OnInit {
  user = signal<User | null>(null);
  page = signal('hikes');
  busy = signal(false);
  message = signal('');
  error = signal('');
  hikes = signal<Hike[]>([]);
  trails = signal<Trail[]>([]);
  details = signal<Hike | null>(null);
  registrations = signal<Registration[]>([]);
  profile = signal<Profile | null>(null);
  members = signal<Member[]>([]);
  managed = signal<Managed[]>([]);
  report = signal<Report | null>(null);
  levels = ['DEBUTANT', 'INTERMEDIAIRE', 'AVANCE', 'EXPERT'];
  difficulties = ['FACILE', 'MODERE', 'DIFFICILE', 'TRES_DIFFICILE'];
  loginForm = { email: '', password: '' };
  signup = { invitationCode: '', email: '', password: '', firstName: '', lastName: '',
    birthDate: '', skillLevel: 'DEBUTANT', waiverAccepted: false, guardianName: '',
    emergencyContactName: '', emergencyContactPhone: '', emergencyContactRelationship: '' };
  filters = { trailId: '', date: '', difficulty: '', matchSkillLevel: false };
  profileForm = { firstName: '', lastName: '', email: '', skillLevel: 'DEBUTANT' };
  createForm = { trailId: '', title: '', description: '', startDateTime: '',
    durationMinutes: 60, capacity: 5, registrationDeadline: '' };
  selectedMember = '';
  membershipStatus = 'ACTIVE';
  certification = { certificationNumber: '', issueDate: this.today(), expirationDate: '', organizerLevel: 'EXPERT' };
  reportForm = { trailId: '', start: this.today(-30), end: this.today(30) };
  reminderDate = this.today();

  ngOnInit() { void this.run(async () => {
    const response = await fetch('/api/auth/me', { credentials: 'same-origin' });
    if (response.ok) this.user.set(await response.json());
    else if (response.status !== 401) throw new Error('Impossible de vérifier la connexion.');
    if (this.user()) await this.loadTrails();
    await this.loadHikes();
  }); }
  today(offset = 0) {
    const d = new Date(); d.setDate(d.getDate() + offset);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }
  has(role: string) { return this.user()?.roles.includes(role) ?? false; }
  canManage() { return this.has('ORGANISATEUR') || this.has('ADMINISTRATEUR'); }
  label(value: string) { return value.replaceAll('_', ' '); }
  canCancelRegistration(r: Registration) {
    return r.status !== 'ANNULEE' && ['OUVERTE', 'COMPLETE'].includes(r.hikeStatus)
      && new Date(r.registrationDeadline).getTime() > Date.now();
  }
  canCancelHike(h: Managed) { return h.status !== 'ANNULEE' && new Date(h.start).getTime() > Date.now(); }
  async run(action: () => Promise<void>) {
    if (this.busy()) return;
    this.busy.set(true); this.error.set(''); this.message.set('');
    try { await action(); }
    catch (e) { this.error.set(e instanceof Error ? e.message : 'Une erreur est survenue.'); }
    finally { this.busy.set(false); }
  }
  private async api<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
    const headers: Record<string, string> = {};
    if (method !== 'GET') {
      const csrfResponse = await fetch('/api/auth/csrf', { credentials: 'same-origin' });
      if (!csrfResponse.ok) throw new Error('Impossible de préparer la requête.');
      const csrf = await csrfResponse.json();
      headers[csrf.headerName] = csrf.token;
      if (body !== undefined) headers['Content-Type'] = 'application/json';
    }
    const response = await fetch(path, { method, headers, credentials: 'same-origin',
      body: body === undefined ? undefined : JSON.stringify(body) });
    if (!response.ok) {
      const data = await response.json().catch(() => ({}));
      if (response.status === 401 && !path.endsWith('/login')) {
        this.user.set(null); this.page.set('login'); this.clearPrivateData();
      }
      throw new Error(data.message || (response.status === 403 ? 'Accès refusé. Reconnectez-vous si vos rôles ont changé.' : `Erreur ${response.status}.`));
    }
    const text = await response.text();
    return text ? JSON.parse(text) as T : undefined as T;
  }
  private clearPrivateData() {
    this.trails.set([]); this.registrations.set([]); this.members.set([]);
    this.managed.set([]); this.profile.set(null); this.report.set(null); this.details.set(null);
  }
  async loadTrails() { this.trails.set(await this.api<Trail[]>('/api/trails')); }
  async loadHikes() {
    const query = new URLSearchParams();
    if (this.filters.trailId) query.set('trailId', this.filters.trailId);
    if (this.filters.date) query.set('date', this.filters.date);
    if (this.filters.difficulty) query.set('difficulty', this.filters.difficulty);
    if (this.user() && this.filters.matchSkillLevel) query.set('matchSkillLevel', 'true');
    this.hikes.set(await this.api<Hike[]>('/api/hikes?' + query));
    this.details.set(null);
  }
  navigate(page: string) { void this.run(async () => {
    this.page.set(page);
    if (page === 'hikes') await this.loadHikes();
    if (page === 'registrations') await this.loadRegistrations();
    if (page === 'profile') await this.loadProfile();
    if (page === 'managed') await this.loadManaged();
    if (page === 'admin') {
      this.members.set(await this.api<Member[]>('/api/admin/hikers'));
      if (!this.selectedMember && this.members().length) this.chooseMember(this.members()[0].id);
    }
  }); }
  login() { void this.run(async () => {
    this.user.set(await this.api<User>('/api/auth/login', 'POST', this.loginForm));
    this.loginForm.password = '';
    await this.loadTrails(); await this.loadHikes(); this.page.set('hikes');
    this.message.set('Connexion réussie.');
  }); }
  logout() { void this.run(async () => {
    await this.api('/api/auth/logout', 'POST'); this.user.set(null); this.clearPrivateData();
    this.filters = { trailId: '', date: '', difficulty: '', matchSkillLevel: false };
    await this.loadHikes(); this.page.set('hikes'); this.message.set('Vous êtes déconnecté.');
  }); }
  registerAccount() { void this.run(async () => {
    await this.api('/api/auth/register', 'POST', { ...this.signup, guardianName: this.signup.guardianName || null });
    this.loginForm.email = this.signup.email; this.signup.password = '';
    this.signup.invitationCode = ''; this.page.set('login');
    this.message.set('Compte créé. Connectez-vous avec votre courriel et votre mot de passe.');
  }); }
  showDetails(id: string) { void this.run(async () => {
    this.details.set(await this.api<Hike>('/api/hikes/' + id));
  }); }
  registerHike(id: string) { void this.run(async () => {
    const result = await this.api<{ message: string }>('/api/hikes/' + id + '/registrations', 'POST');
    await this.loadHikes(); await this.loadRegistrations(); this.page.set('registrations');
    this.message.set(result.message);
  }); }
  async loadRegistrations() {
    this.registrations.set(await this.api<Registration[]>('/api/my/registrations'));
  }
  cancelRegistration(id: string) {
    if (!confirm('Annuler cette inscription ?')) return;
    void this.run(async () => {
      await this.api('/api/registrations/' + id, 'DELETE'); await this.loadRegistrations();
      this.message.set('Inscription annulée.');
    });
  }
  async loadProfile() {
    const p = await this.api<Profile>('/api/profile'); this.profile.set(p);
    const [firstName, ...rest] = p.name.split(' ');
    this.profileForm = { firstName, lastName: rest.join(' '), email: p.email, skillLevel: p.skillLevel };
  }
  saveProfile() { void this.run(async () => {
    await this.api('/api/profile', 'PUT', this.profileForm); await this.loadProfile();
    this.message.set('Profil enregistré.');
  }); }
  createHike() { void this.run(async () => {
    await this.api('/api/hikes', 'POST', { ...this.createForm,
      startDateTime: new Date(this.createForm.startDateTime).toISOString(),
      registrationDeadline: new Date(this.createForm.registrationDeadline).toISOString() });
    this.createForm.title = ''; this.createForm.description = '';
    await this.loadManaged(); this.page.set('managed'); this.message.set('Randonnée créée.');
  }); }
  async loadManaged() { this.managed.set(await this.api<Managed[]>('/api/managed/hikes')); }
  cancelHike(id: string) {
    const reason = prompt('Motif de l’annulation :'); if (!reason?.trim()) return;
    void this.run(async () => {
      await this.api('/api/hikes/' + id + '/cancel', 'POST', { reason });
      await this.loadManaged(); this.message.set('Randonnée annulée. Les participants sont avisés par courriel.');
    });
  }
  chooseMember(id: string) {
    this.selectedMember = id;
    this.membershipStatus = this.members().find(m => m.id === id)?.membershipStatus || 'ACTIVE';
  }
  selectedMemberData() { return this.members().find(m => m.id === this.selectedMember); }
  saveMembership() { void this.run(async () => {
    await this.api('/api/admin/hikers/' + this.selectedMember + '/membership', 'PUT',
      { membershipStatus: this.membershipStatus });
    this.members.set(await this.api<Member[]>('/api/admin/hikers'));
    this.message.set('Adhésion mise à jour.');
  }); }
  addCertification() { void this.run(async () => {
    await this.api('/api/admin/hikers/' + this.selectedMember + '/certifications', 'POST', this.certification);
    this.members.set(await this.api<Member[]>('/api/admin/hikers'));
    this.certification.certificationNumber = '';
    this.message.set('Certification ajoutée. Le membre doit se reconnecter pour actualiser ses rôles.');
  }); }
  generateReport() { void this.run(async () => {
    this.report.set(await this.api<Report>('/api/admin/reports/trail-usage?' + new URLSearchParams(this.reportForm)));
  }); }
  closeDue() { void this.run(async () => {
    const result = await this.api<{ closed: number }>('/api/admin/tasks/close', 'POST');
    this.message.set(`${result.closed} randonnée(s) arrivée(s) à échéance traitée(s).`);
  }); }
  sendReminders() { void this.run(async () => {
    const result = await this.api<{ message: string }>('/api/admin/tasks/reminders', 'POST', { executionDate: this.reminderDate });
    this.message.set(result.message);
  }); }
}
