/** Modèles échangés avec l'API REST du backend (miroir des DTO de la couche application). */

export type Role = 'HIKER' | 'ORGANIZER' | 'ADMINISTRATOR';

export interface Session {
  userId: string;
  email: string;
  displayName: string;
  roles: Role[];
  hiker: boolean;
}

export interface GeoPoint {
  latitude: number;
  longitude: number;
}

export interface HikeSummary {
  hikeId: string;
  title: string;
  trailName: string;
  difficulty: string;
  startDateTime: string;
  startingPoint: string;
  organizerName: string;
  status: string;
  remainingSpots: number;
}

export interface StatusTransition {
  from: string | null;
  to: string;
  actorName: string;
  at: string;
  reason: string | null;
}

export interface HikeDetails {
  hikeId: string;
  title: string;
  description: string;
  trailId: string;
  trailName: string;
  difficulty: string;
  startDateTime: string;
  expectedDurationMinutes: number;
  registrationDeadline: string;
  capacity: number;
  confirmedCount: number;
  waitlistCount: number;
  remainingSpots: number;
  status: string;
  completed: boolean;
  acceptsRegistrations: boolean;
  organizerId: string;
  organizerName: string;
  startingPoint: string;
  trailStart: GeoPoint;
  meetingPoint: GeoPoint;
  meetingPointChosen: boolean;
  route: GeoPoint[][];
  reminderSent: boolean;
  history: StatusTransition[];
}

export interface Trail {
  trailId: string;
  nccId: string;
  name: string;
  difficulty: string;
  season: string;
  sector: string;
  hikingAllowed: boolean;
  startingPoint: string;
  start: GeoPoint;
  route: GeoPoint[][];
}

export interface Address {
  street: string;
  city: string;
  province: string;
  postalCode: string;
}

export interface EmergencyContact {
  name: string;
  phone: string;
}

export interface Certification {
  certificateNumber: string;
  issueDate: string;
  expiryDate: string;
  organizerLevel: string;
}

export interface HikerProfile {
  hikerId: string;
  email: string;
  firstName: string;
  lastName: string;
  phone: string;
  address: Address;
  dateOfBirth: string;
  emergencyContact: EmergencyContact;
  skillLevel: string;
  membershipStatus: string;
  guardianName: string | null;
  certification: Certification | null;
}

export interface Registration {
  registrationId: string;
  hikeId: string;
  hikeTitle: string;
  trailName: string;
  hikeStart: string;
  hikeStatus: string;
  status: string;
  waitlistPosition: number | null;
  registeredAt: string;
  cancellable: boolean;
}

export interface Participant {
  registrationId: string;
  hikerId: string;
  name: string;
  email: string;
  phone: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  status: string;
  waitlistPosition: number | null;
}

export interface TrailUsageRow {
  trailId: string;
  trailName: string;
  from: string;
  to: string;
  hikeCount: number;
  confirmedParticipants: number;
  cancelledHikes: number;
}

export interface InvitationCode {
  code: string;
  used: boolean;
  usedAt: string | null;
}

export interface HikerRegistration {
  invitationCode: string;
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  phone: string;
  address: Address;
  dateOfBirth: string;
  emergencyContact: EmergencyContact;
  skillLevel: string;
  waiverAccepted: boolean;
  guardianName: string | null;
}

export interface HikeCreate {
  trailId: string;
  title: string;
  description: string;
  startDateTime: string;
  expectedDurationMinutes: number;
  registrationDeadline: string;
  capacity: number;
  meetingPointLatitude: number | null;
  meetingPointLongitude: number | null;
}

export interface ProfileUpdate {
  firstName: string;
  lastName: string;
  phone: string;
  address: Address;
  emergencyContact: EmergencyContact;
  newPassword: string | null;
}
