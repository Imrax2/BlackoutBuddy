// BlackoutBuddy data model: one type per sample-pack CSV (see data/sample-pack/FIELDS.md).
// Empty CSV cells become null. They are never filled in with a guess.

export const RESOURCE_TYPES = [
  "medicine cooling",
  "power for a medical device",
  "food cooling",
  "phone charging",
  "drinking water",
  "warm room",
  "hot meals",
] as const;
export type ResourceType = (typeof RESOURCE_TYPES)[number];

export interface Zone {
  zone: string;
  streets: string;
  power: "on" | "off";
  off_since: string | null;
  expected_back: string | null;
}

export interface Household {
  household_id: string;
  name: string;
  kind: "household" | "place";
  address: string;
  zone: string;
  people: number;
  phone: string;
  registered_at: string;
}

export interface Need {
  need_id: string;
  household_id: string;
  need_type: ResourceType;
  life_critical: boolean;
  details: string;
  active_when: "now" | "if power goes out";
  reported_at: string;
}

export interface Resource {
  resource_id: string;
  household_id: string;
  resource_type: ResourceType;
  power_source: "grid" | "generator" | "none";
  capacity: string | null;
  available_until: string | null;
  confirmed: boolean;
  confirmed_by: string | null;
  confirmed_at: string | null;
  notes: string | null;
}

export interface Dataset {
  zones: Zone[];
  households: Household[];
  needs: Need[];
  resources: Resource[];
  /** the scenario clock of this snapshot, "YYYY-MM-DD HH:MM" */
  now_text?: string;
}

export type CsvFile = "zones.csv" | "households.csv" | "needs.csv" | "resources.csv";

/** One field the matcher used, exactly as it appears in the CSV. */
export interface Cite {
  file: CsvFile;
  id: string;
  field: string;
  value: string | null;
}
