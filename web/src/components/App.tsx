"use client";

import { useEffect, useMemo, useState } from "react";
import {
  ArrowLeft, ChevronDown, FileText, HandHeart, ListTodo, Lock, Map as MapIcon, Phone, ShieldCheck, Star, User, Users, X,
  type LucideIcon,
} from "lucide-react";
import type { Cite, Dataset, Household, Need, Resource } from "@/lib/types";
import { runMatcher, type MatchRun, type NeedResult, type Option } from "@/lib/matcher";
import { NOW_TEXT, SNAPSHOTS, loadDataset, shortTime, toMs, type SnapshotId } from "@/lib/dataset";
import { diffSnapshots } from "@/lib/diff";
import { fakeGps } from "@/lib/mapgeo";
import { MEDICAL_GROUP, findHelp, isMedicalHelp, type Candidate } from "@/lib/ask";
import { RESOURCE_TYPES, type ResourceType } from "@/lib/types";
import { HOUSE_STATUS, NEED_STATUS, PILL, RED, TYPE_ICON, TYPE_LABEL, houseStatus, type HouseStatus } from "@/lib/ui";
import dynamic from "next/dynamic";
import Image from "next/image";
import StreetMap, { type Placement } from "./StreetMap";

// three.js loads only when someone opens the 3D view
const Map3D = dynamic(() => import("./Map3D"), {
  ssr: false,
  loading: () => <p className="p-6 text-sm text-[#6b6b6b]">Loading 3D…</p>,
});

type Role = "coordinator" | "resident";
type Tab = "needs" | "offers" | "people";

/** Trust is the coordinator's own list of people they already know. It never changes a match. */
const TRUST_KEY = "blackoutbuddy.trusted";
const readTrusted = (): Set<string> => {
  if (typeof window === "undefined") return new Set();
  try { return new Set(JSON.parse(window.localStorage.getItem(TRUST_KEY) ?? "[]") as string[]); } catch { return new Set(); }
};

/*
 * Grid at 1440: rail 56 + queue 384 + detail 400 (when open) + map 1fr.
 * Phone: one region at a time (queue, detail or map) with a bottom bar.
 */
export default function App() {
  const [snaps, setSnaps] = useState<Record<SnapshotId, Dataset> | null>(null);
  const [snap, setSnap] = useState<SnapshotId>("1130");
  const [notice, setNotice] = useState("");
  const [question, setQuestion] = useState("");
  const [me, setMe] = useState<[number, number] | null>(null);
  const [asking, setAsking] = useState(false);
  const [answer, setAnswer] = useState<{ types: ResourceType[]; note: string; question: string } | null>(null);
  const ask = async (q: string, forced?: ResourceType) => {
    if (!q.trim()) return;
    setAsking(true);
    let types: ResourceType[] = [], note = "";
    if (forced) { types = [forced]; note = "You picked the kind of help."; }
    else {
      try {
        const j = await fetch("/api/ask", { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ question: q }) }).then((r) => r.json());
        note = j.note;
        if (j.type && !(j.unclear && isMedicalHelp(q))) types = [j.type];
        else if (isMedicalHelp(q)) { types = MEDICAL_GROUP; note += " \"Medical help\" can mean two things, so both are shown."; }
      } catch { note = "Could not reach the server."; }
    }
    setAnswer({ types, note, question: q });
    setAsking(false);
  };
  const data = snaps ? snaps[snap] : null;
  const [place, setPlace] = useState<Placement | null>(null);
  const [role, setRole] = useState<Role>("coordinator");
  const [tab, setTab] = useState<Tab>("needs");
  const [household, setHousehold] = useState<string | null>(null);
  const [openNeed, setOpenNeed] = useState<string | null>(null);
  const [phoneMap, setPhoneMap] = useState(false);
  const [three, setThree] = useState(false);
  const [trusted, setTrusted] = useState<Set<string>>(readTrusted);
  const toggleTrust = (id: string) => {
    const next = new Set(trusted);
    if (next.has(id)) next.delete(id); else next.add(id);
    setTrusted(next);
    window.localStorage.setItem(TRUST_KEY, JSON.stringify([...next]));
  };
  const [confirmed, setConfirmed] = useState<Record<string, string>>({}); // need_id -> time

  useEffect(() => {
    Promise.all([loadDataset("0930"), loadDataset("1130")]).then(([a, b]) => setSnaps({ "0930": a, "1130": b }));
    fetch("/data/operator-notice-1130.txt").then((r) => r.text()).then(setNotice);
    fetch("/data/placement.json").then((r) => r.json()).then(setPlace);
  }, []);
  const runs = useMemo(() => (snaps ? {
    "0930": runMatcher(snaps["0930"], toMs(snaps["0930"].now_text!)),
    "1130": runMatcher(snaps["1130"], toMs(snaps["1130"].now_text!)),
  } : null), [snaps]);
  const run = runs ? runs[snap] : null;
  // fake GPS: a random building beside a street with no power, picked once per page load
  const [gps, setGps] = useState<[number, number] | null>(null);
  useEffect(() => {
    if (snaps && place && !gps) setGps(fakeGps(snaps["1130"], place)); // eslint-disable-line react-hooks/set-state-in-effect
  }, [snaps, place, gps]);
  const myPos = me ?? gps;
  const found = useMemo(() => {
    if (!data || !answer?.types.length) return { list: [] as Candidate[], map: new Map<string, number>(), notWorking: 0 };
    const f = findHelp(answer.types, data, trusted, toMs(data.now_text!), place && myPos ? { pos: myPos, xy: new Map(Object.entries(place.households).map(([k, v]) => [k, v.xy as [number, number]])) } : undefined);
    const list = f.candidates.slice(0, 3);
    return { list, map: new Map(list.map((c, i) => [c.household_id, i + 1] as [string, number])), notWorking: f.notWorking.length, total: f.candidates.length };
  }, [data, answer, trusted, place, myPos]);
  const changes = useMemo(() => (snaps && runs ? diffSnapshots(snaps["0930"], runs["0930"], snaps["1130"], runs["1130"]) : []), [snaps, runs]);

  if (!data || !run || !place) {
    return <div className="flex h-screen items-center justify-center text-sm text-[#6b6b6b]">Loading Linden Hill…</div>;
  }

  const hh = new Map(data.households.map((h) => [h.household_id, h]));
  const res = new Map(data.resources.map((r) => [r.resource_id, r]));
  const needById = new Map(data.needs.map((n) => [n.need_id, n]));
  const results = [...run.results.values()];
  const active = results.filter((r) => r.active);
  const waiting = active.filter((r) => r.handoff && !confirmed[r.need_id]);
  const critWaiting = waiting.filter((r) => needById.get(r.need_id)!.life_critical);
  const stats = {
    active: active.length,
    waiting: waiting.length,
    matched: active.filter((r) => r.status === "matched").length + Object.keys(confirmed).length,
    later: results.length - active.length,
  };
  const off = data.zones.filter((z) => z.power === "off");
  const on = data.zones.filter((z) => z.power !== "off");

  // map link for the open need: need household -> matched (or lead) resource owner
  const link = (() => {
    if (!openNeed) return null;
    const r = run.results.get(openNeed)!;
    const rid = r.match ?? r.options.find((o) => o.verdict === "lead" || o.verdict === "unclear")?.resource_id;
    if (!rid) return null;
    return { from: needById.get(openNeed)!.household_id, to: res.get(rid)!.household_id, tone: (r.status === "matched" || r.status === "confirm" ? "ok" : "warn") as "ok" | "warn" };
  })();

  const focusNeed = (id: string) => { setOpenNeed(openNeed === id ? null : id); setHousehold(null); setTab("needs"); setPhoneMap(false); };
  const pickHousehold = (id: string) => { setHousehold(id); setOpenNeed(null); setPhoneMap(false); };
  const closeDetail = () => { setOpenNeed(null); setHousehold(null); };
  const detailOpen = Boolean(openNeed || household);
  const need = openNeed ? needById.get(openNeed)! : null;

  return (
    <div className="flex h-dvh w-screen overflow-hidden bg-[#f8f8f8] text-[#0a0a0a]">
      {/* ---------- rail (desktop) ---------- */}
      <nav aria-label="Main" className="hidden w-14 flex-none flex-col items-center border-r border-[#e6e6e6] bg-[#f8f8f8] py-3 lg:flex">
        <Mark />
        <div className="mt-5 flex flex-col gap-1">
          <RailButton icon={ListTodo} label={`Needs, ${data.needs.length}`} active={tab === "needs"} onClick={() => setTab("needs")} />
          <RailButton icon={HandHeart} label={`Offers, ${data.resources.length}`} active={tab === "offers"} onClick={() => setTab("offers")} />
          <RailButton icon={Users} label={`People, ${data.households.length}`} active={tab === "people"} onClick={() => setTab("people")} />
        </div>
        <div className="mt-auto flex flex-col gap-1">
          <RailButton icon={ShieldCheck} label="View as coordinator" active={role === "coordinator"} onClick={() => setRole("coordinator")} />
          <RailButton icon={User} label="View as resident" active={role === "resident"} onClick={() => setRole("resident")} />
        </div>
      </nav>

      {/* ---------- queue ---------- */}
      <section aria-label="Queue"
        className={`${detailOpen || phoneMap ? "hidden lg:flex" : "flex"} min-w-0 flex-1 flex-col border-r border-[#e6e6e6] bg-white pb-16 lg:w-[384px] lg:flex-none lg:pb-0`}>
        <header className="px-6 pt-5">
          <div className="flex flex-wrap items-center justify-between gap-x-3 gap-y-1 text-xs text-[#6b6b6b]">
            <span className="flex items-center gap-2"><span className="lg:hidden"><Mark small /></span>BlackoutBuddy · Linden Hill, Westmere</span>
            <span className="tabular-nums">Thu 18 Dec, {(data.now_text ?? NOW_TEXT).split(" ")[1]}</span>
          </div>
          <h1 className="mt-3 text-2xl font-semibold tracking-[-0.01em]">Linden Hill outage</h1>
          <p className="mt-1 text-sm text-[#3d3d3d]">
            {critWaiting.length > 0
              ? <><span className="font-medium text-[#c4242a]">{critWaiting.length} life-critical {critWaiting.length === 1 ? "need waits" : "needs wait"} on a person.</span> </>
              : <>No life-critical need is waiting. </>}
            {off.map((z) => <span key={z.zone}>{z.streets}: no power since {shortTime(z.off_since)}, estimated back {shortTime(z.expected_back)}. </span>)}
            {on.length > 0 && <span className="text-[#6b6b6b]">{on.map((z) => z.streets).join(", ")} have power.</span>}
          </p>

          <dl className="mt-4 grid grid-cols-4 divide-x divide-[#e6e6e6] rounded-lg border border-[#e6e6e6]">
            <Kpi label="Active" value={stats.active} />
            <Kpi label="Waiting" value={stats.waiting} bad={stats.waiting > 0} />
            <Kpi label="Matched" value={stats.matched} />
            <Kpi label="Not yet" value={stats.later} />
          </dl>

          <div className="mt-3 flex items-center justify-between gap-2 text-[13px]">
            <div role="group" aria-label="Data snapshot" className="flex rounded-md border border-[#d4d4d4] bg-white p-0.5">
              {SNAPSHOTS.map((s) => (
                <button key={s.id} onClick={() => setSnap(s.id)} aria-pressed={snap === s.id}
                  className={`h-7 rounded px-3 font-medium focus-visible:outline-2 focus-visible:outline-[#141414] ${snap === s.id ? "bg-[#141414] text-white" : "text-[#3d3d3d] hover:bg-[#f2f2f2]"}`}>
                  {s.label}{s.id === "1130" ? " operator update" : ""}
                </button>
              ))}
            </div>
          </div>
          {snap === "1130" && (
            <details className="mt-3 rounded-lg border border-[#e6e6e6] bg-[#f8f8f8] text-[13px]">
              <summary className="cursor-pointer px-3 py-2 font-medium">Changed since 09:30 · {changes.length}</summary>
              <ul className="space-y-1.5 px-3 pb-2 text-[#3d3d3d]">
                {changes.map((c) => (
                  <li key={c.kind + c.id}>
                    {c.kind === "need"
                      ? <button onClick={() => focusNeed(c.id)} className="text-left underline decoration-[#bdbdbd] underline-offset-2 hover:decoration-[#141414]">{c.text}</button>
                      : c.text}
                  </li>
                ))}
              </ul>
              {notice && (
                <details className="border-t border-[#e6e6e6] px-3 py-2 text-xs text-[#5f5f5f]">
                  <summary className="cursor-pointer font-medium text-[#3d3d3d]">Operator notice, verbatim</summary>
                  <p className="mt-1 whitespace-pre-line">{notice.trim()}</p>
                </details>
              )}
            </details>
          )}

          <div className="mt-4 flex items-center justify-between border-b border-[#e6e6e6] lg:hidden">
            <div className="flex">
              <Underline active={tab === "needs"} onClick={() => setTab("needs")}>Needs {data.needs.length}</Underline>
              <Underline active={tab === "offers"} onClick={() => setTab("offers")}>Offers {data.resources.length}</Underline>
              <Underline active={tab === "people"} onClick={() => setTab("people")}>People {data.households.length}</Underline>
            </div>
            <RoleSwitch role={role} setRole={setRole} />
          </div>
          <div className="mt-5 hidden items-baseline justify-between lg:flex">
            <h2 className="text-base font-medium">{tab === "needs" ? "Needs" : tab === "offers" ? "Offers" : "People"}</h2>
            <span className="text-xs text-[#6b6b6b]">{role === "coordinator" ? "Coordinator view" : "Resident view: private details hidden"}</span>
          </div>
        </header>

        <div className="flex-1 overflow-y-auto px-3 pb-6 pt-1">
          {tab === "needs"
            ? <NeedsList data={data} run={run} role={role} openNeed={openNeed} onOpen={focusNeed} confirmed={confirmed} hh={hh} />
            : tab === "offers"
              ? <OffersList data={data} run={run} role={role} selected={household} onHousehold={pickHousehold} />
              : <PeopleTable data={data} run={run} role={role} trusted={trusted} onToggle={toggleTrust} selected={household} onOpen={pickHousehold} />}
        </div>
      </section>

      {/* ---------- detail ---------- */}
      {detailOpen && (
        <section aria-label="Detail" className="flex min-w-0 flex-1 flex-col border-r border-[#e6e6e6] bg-white pb-16 lg:w-[400px] lg:flex-none lg:pb-0">
          <div className="flex items-center justify-between px-6 pt-4">
            <button onClick={closeDetail} className="inline-flex h-8 items-center gap-1.5 rounded-md pr-2 text-sm text-[#3d3d3d] hover:text-[#0a0a0a] focus-visible:outline-2 focus-visible:outline-[#141414]">
              <ArrowLeft size={16} strokeWidth={1.75} /> Back to {tab}
            </button>
            <button onClick={closeDetail} aria-label="Close" className="hidden h-8 w-8 place-items-center rounded-md text-[#6b6b6b] hover:bg-[#eeeeee] lg:grid">
              <X size={16} strokeWidth={1.75} />
            </button>
          </div>
          <div className="flex-1 overflow-y-auto px-6 pb-8 pt-3">
            {need ? (
              <NeedDetail need={need} result={run.results.get(need.need_id)!} home={hh.get(need.household_id)!} hh={hh} res={res} role={role}
                done={confirmed[need.need_id]} onConfirm={() => setConfirmed({ ...confirmed, [need.need_id]: (data.now_text ?? NOW_TEXT).split(" ")[1] })} />
            ) : household ? (
              <HouseholdDetail id={household} data={data} run={run} role={role} onNeed={focusNeed} trusted={trusted.has(household)} onToggleTrust={() => toggleTrust(household)} />
            ) : null}
          </div>
        </section>
      )}

      {/* ---------- map ---------- */}
      <main className={`${phoneMap ? "flex" : "hidden lg:flex"} relative min-w-0 flex-1 flex-col pb-16 lg:pb-0`}>
        <div className="relative min-h-0 flex-1">
          {three
            ? <Map3D data={data} run={run} place={place} role={role} trusted={trusted} found={found.map} me={myPos} onMove={setMe} selectedHousehold={household} link={link} onSelect={pickHousehold} />
            : <StreetMap data={data} run={run} place={place} role={role} trusted={trusted} found={found.map} me={myPos} onMove={setMe} selectedHousehold={household} link={link} onSelect={pickHousehold} />}
          <section aria-label="Ask" className="absolute left-4 top-3 z-10 w-[min(360px,calc(100%-8rem))] text-[13px]">
            <form onSubmit={(e) => { e.preventDefault(); ask(question); }} className="flex rounded-md border border-[#d4d4d4] bg-white p-0.5">
              <input value={question} onChange={(e) => setQuestion(e.target.value)} aria-label="Ask where to find help"
                placeholder="Where do I find medical help?" className="h-8 min-w-0 flex-1 rounded px-3 text-[13px] outline-none placeholder:text-[#6b6b6b] focus-visible:outline-2 focus-visible:outline-[#141414]" />
              <button type="submit" disabled={asking || !question.trim()} className="h-8 rounded bg-[#141414] px-3 font-medium text-white disabled:opacity-50">{asking ? "…" : "Ask"}</button>
            </form>
            {answer && (
              <div className="mt-2 rounded-md border border-[#d4d4d4] bg-white p-3">
                <div className="flex items-start justify-between gap-2">
                  <p className="font-medium text-[#0a0a0a]">{answer.types.length ? answer.types.map((t) => TYPE_LABEL[t]).join(" or ") : "I could not tell what kind of help you mean."}</p>
                  <button onClick={() => setAnswer(null)} aria-label="Close answer" className="-mr-1 -mt-1 grid h-6 w-6 flex-none place-items-center rounded hover:bg-[#eeeeee]"><X size={14} aria-hidden /></button>
                </div>
                {!answer.types.length && (
                  <div className="mt-2 flex flex-wrap gap-1.5">
                    {RESOURCE_TYPES.map((t) => <button key={t} onClick={() => ask(answer.question, t)} className="rounded-full border border-[#d4d4d4] px-2.5 py-1 hover:bg-[#f2f2f2]">{TYPE_LABEL[t]}</button>)}
                  </div>
                )}
                <ol className="mt-2 space-y-2">
                  {found.list.map((c, i) => {
                    const h = hh.get(c.household_id)!;
                    return (
                      <li key={c.resource_id}>
                        <button onClick={() => pickHousehold(c.household_id)} className="flex w-full items-start gap-2 text-left">
                          <span className="mt-0.5 grid h-5 w-5 flex-none place-items-center rounded-full border border-[#141414] text-[11px] font-bold">{i + 1}</span>
                          <span>
                            <span className="flex items-center gap-1.5 font-medium">
                              {role === "resident" ? h.address : h.name}
                              {c.trusted && <Star size={12} strokeWidth={1.5} fill="#141414" aria-label="Trusted" />}
                            </span>
                            <span className="block text-[#5f5f5f]">{role === "resident" ? TYPE_LABEL[c.type] : h.address} · {c.tier === "confirmed" ? "confirmed" : "not confirmed, a lead only"}{c.distance_m != null && ` · about ${c.distance_m} m from you`}</span>
                            <span className="block text-[#5f5f5f]">{c.reasons[0]}</span>
                          </span>
                        </button>
                      </li>
                    );
                  })}
                </ol>
                {answer.types.length > 0 && found.list.length === 0 && <p className="mt-2 text-[#3d3d3d]">Nobody working offers this right now. A coordinator has to find another way.</p>}
                {found.list.length > 0 && <p className="mt-2 text-[#5f5f5f]">Starred people are your trusted ones and come first, then the closest. Tap the map to move the You spot. The numbers match the buildings on the map. A person confirms before anyone relies on it.{found.notWorking > 0 && ` ${found.notWorking} offer${found.notWorking > 1 ? "s" : ""} not working because the power is out.`}</p>}
              </div>
            )}
          </section>
          <div role="group" aria-label="Map view" className="absolute right-4 top-3 flex rounded-md border border-[#d4d4d4] bg-white p-0.5 text-[13px]">
            {([["2D", false], ["3D", true]] as const).map(([label, v]) => (
              <button key={label} onClick={() => setThree(v)} aria-pressed={three === v}
                className={`h-7 rounded px-3 font-medium transition-colors focus-visible:outline-2 focus-visible:outline-[#141414] ${three === v ? "bg-[#141414] text-white" : "text-[#3d3d3d] hover:bg-[#f2f2f2]"}`}>
                {label}
              </button>
            ))}
          </div>
        </div>
        <MapKey data={data} run={run} place={place} role={role} trusted={trusted} />
      </main>

      {/* ---------- bottom bar (phone) ---------- */}
      <nav aria-label="Main" className="fixed inset-x-0 bottom-0 z-40 grid h-16 grid-cols-4 border-t border-[#e6e6e6] bg-white lg:hidden">
        <BarButton icon={ListTodo} label="Needs" active={!phoneMap && tab === "needs"} onClick={() => { setTab("needs"); setPhoneMap(false); closeDetail(); }} />
        <BarButton icon={HandHeart} label="Offers" active={!phoneMap && tab === "offers"} onClick={() => { setTab("offers"); setPhoneMap(false); closeDetail(); }} />
        <BarButton icon={Users} label="People" active={!phoneMap && tab === "people"} onClick={() => { setTab("people"); setPhoneMap(false); closeDetail(); }} />
        <BarButton icon={MapIcon} label="Map" active={phoneMap} onClick={() => { setPhoneMap(true); closeDetail(); }} />
      </nav>
    </div>
  );
}

/* ================= shell parts ================= */

/** The mark: the BlackoutBuddy mascot (public/logo.svg). */
function Mark({ small }: { small?: boolean }) {
  const w = small ? 22 : 34;
  return <Image src="/logo.svg" alt="BlackoutBuddy" width={w} height={Math.round((w * 588) / 672)} unoptimized priority />;
}

function RailButton({ icon: Icon, label, active, onClick }: { icon: LucideIcon; label: string; active: boolean; onClick: () => void }) {
  return (
    <button onClick={onClick} aria-label={label} title={label} aria-pressed={active}
      className={`grid h-10 w-10 place-items-center rounded-lg transition-colors focus-visible:outline-2 focus-visible:outline-[#141414] ${active ? "bg-[#e5e5e5] text-[#0a0a0a]" : "text-[#6b6b6b] hover:bg-[#eeeeee] hover:text-[#0a0a0a]"}`}>
      <Icon size={18} strokeWidth={1.75} />
    </button>
  );
}

function BarButton({ icon: Icon, label, active, onClick }: { icon: LucideIcon; label: string; active: boolean; onClick: () => void }) {
  return (
    <button onClick={onClick} aria-pressed={active}
      className={`flex flex-col items-center justify-center gap-1 text-xs ${active ? "text-[#0a0a0a]" : "text-[#6b6b6b]"}`}>
      <Icon size={20} strokeWidth={active ? 2 : 1.75} />{label}
    </button>
  );
}

function RoleSwitch({ role, setRole }: { role: Role; setRole: (r: Role) => void }) {
  return (
    <div className="mb-1.5 flex rounded-md bg-[#eeeeee] p-0.5 text-xs">
      {(["coordinator", "resident"] as Role[]).map((r) => (
        <button key={r} onClick={() => setRole(r)} aria-pressed={role === r}
          className={`h-7 rounded px-2.5 capitalize ${role === r ? "bg-white text-[#0a0a0a]" : "text-[#5f5f5f]"}`}>{r}</button>
      ))}
    </div>
  );
}

function Underline({ active, onClick, children }: { active: boolean; onClick: () => void; children: React.ReactNode }) {
  return (
    <button onClick={onClick} aria-pressed={active}
      className={`-mb-px h-10 border-b-2 px-3 text-sm tabular-nums ${active ? "border-[#141414] text-[#0a0a0a]" : "border-transparent text-[#6b6b6b]"}`}>
      {children}
    </button>
  );
}

function Kpi({ label, value, bad }: { label: string; value: number; bad?: boolean }) {
  return (
    <div className="px-3 py-2.5">
      <dt className="truncate text-xs text-[#6b6b6b]">{label}</dt>
      <dd className={`mt-0.5 text-2xl tabular-nums ${bad ? "text-[#c4242a]" : ""}`}>{value}</dd>
    </div>
  );
}

function Pill({ tone, children }: { tone: keyof typeof PILL; children: React.ReactNode }) {
  return <span className={`inline-flex h-6 flex-none items-center whitespace-nowrap rounded px-2 text-xs font-medium ${PILL[tone]}`}>{children}</span>;
}

function StatusPill({ status, done }: { status: NeedResult["status"]; done?: string }) {
  if (done) return <Pill tone="pos">Confirmed {done}</Pill>;
  const s = NEED_STATUS[status];
  return <Pill tone={s.tone}>{s.label}</Pill>;
}

function Section({ title, children, aside }: { title: string; children: React.ReactNode; aside?: React.ReactNode }) {
  return (
    <section className="mt-6">
      <div className="mb-2 flex items-baseline justify-between gap-3">
        <h3 className="text-sm font-medium">{title}</h3>
        {aside && <span className="text-xs text-[#6b6b6b]">{aside}</span>}
      </div>
      {children}
    </section>
  );
}

/* ================= the queue ================= */

function NeedsList({ data, run, role, openNeed, onOpen, confirmed, hh }: {
  data: Dataset; run: MatchRun; role: Role; openNeed: string | null; onOpen: (id: string) => void;
  confirmed: Record<string, string>; hh: Map<string, Household>;
}) {
  const ordered = run.order.map((id) => data.needs.find((n) => n.need_id === id)!);
  const res = (n: Need) => run.results.get(n.need_id)!;
  const groups: { title: string; note: string; items: Need[] }[] = [
    { title: "Waiting on a person", note: "life-critical first", items: ordered.filter((n) => res(n).active && res(n).handoff && !confirmed[n.need_id]) },
    { title: "Matched", note: "confirmed offer with room", items: ordered.filter((n) => res(n).active && (res(n).status === "matched" || confirmed[n.need_id])) },
    { title: "Not active yet", note: "starts if their power goes", items: ordered.filter((n) => !res(n).active) },
  ];
  return (
    <div>
      {groups.map((g) => (
        <section key={g.title} className="mt-4">
          <h3 className="flex items-baseline gap-2 px-3 pb-1 text-[13px]">
            <span className="font-medium">{g.title}</span>
            <span className="tabular-nums text-[#6b6b6b]">{g.items.length}</span>
            <span className="ml-auto text-xs text-[#6b6b6b]">{g.note}</span>
          </h3>
          {g.items.length === 0
            ? <p className="mx-3 rounded-md border border-dashed border-[#d4d4d4] px-3 py-2.5 text-[13px] text-[#6b6b6b]">Nothing here right now.</p>
            : (
              <ul>
                {g.items.map((n) => (
                  <NeedRow key={n.need_id} need={n} result={res(n)} home={hh.get(n.household_id)!} role={role}
                    open={openNeed === n.need_id} onOpen={() => onOpen(n.need_id)} done={confirmed[n.need_id]} />
                ))}
              </ul>
            )}
        </section>
      ))}
    </div>
  );
}

function NeedRow({ need, result, home, role, open, onOpen, done }: {
  need: Need; result: NeedResult; home: Household; role: Role; open: boolean; onOpen: () => void; done?: string;
}) {
  const hidden = role === "resident" && need.life_critical;
  const Icon = TYPE_ICON[need.need_type];
  return (
    <li>
      <button onClick={onOpen} aria-expanded={open}
        className={`grid w-full grid-cols-[20px_1fr_auto] items-start gap-x-3 rounded-md px-3 py-3 text-left transition-colors focus-visible:outline-2 focus-visible:outline-[#141414] ${open ? "bg-[#eeeeee]" : "hover:bg-[#f6f6f6]"}`}>
        <Icon size={18} strokeWidth={1.75} className="mt-px" color={need.life_critical && result.active ? RED : "#5f5f5f"} aria-hidden />
        <div className="min-w-0">
          <div className="truncate text-sm font-medium">{TYPE_LABEL[need.need_type]}</div>
          <div className="mt-0.5 truncate text-[13px] text-[#5f5f5f]">
            {hidden ? "Private: life-critical" : `${home.name} · ${home.address}`}
          </div>
        </div>
        <div className="flex flex-col items-end gap-1.5">
          <span className="text-xs tabular-nums text-[#6b6b6b]">{shortTime(need.reported_at)}</span>
          <StatusPill status={result.status} done={done} />
        </div>
      </button>
    </li>
  );
}

function OffersList({ data, run, role, selected, onHousehold }: { data: Dataset; run: MatchRun; role: Role; selected: string | null; onHousehold: (id: string) => void }) {
  const usedBy = (rid: string) => [...run.results.values()].filter((r) => r.match === rid).map((r) => r.need_id);
  const groups = [
    { title: "Confirmed", note: "can be matched", items: data.resources.filter((r) => r.confirmed) },
    { title: "Not confirmed", note: "leads, never promised", items: data.resources.filter((r) => !r.confirmed) },
  ];
  return (
    <div>
      {groups.map((g) => (
        <section key={g.title} className="mt-4">
          <h3 className="flex items-baseline gap-2 px-3 pb-1 text-[13px]">
            <span className="font-medium">{g.title}</span>
            <span className="tabular-nums text-[#6b6b6b]">{g.items.length}</span>
            <span className="ml-auto text-xs text-[#6b6b6b]">{g.note}</span>
          </h3>
          <ul>
            {g.items.map((r) => {
              const owner = data.households.find((h) => h.household_id === r.household_id)!;
              const users = usedBy(r.resource_id);
              const Icon = TYPE_ICON[r.resource_type];
              return (
                <li key={r.resource_id}>
                  <button onClick={() => onHousehold(owner.household_id)}
                    className={`grid w-full grid-cols-[20px_1fr_auto] items-start gap-x-3 rounded-md px-3 py-3 text-left transition-colors focus-visible:outline-2 focus-visible:outline-[#141414] ${selected === owner.household_id ? "bg-[#eeeeee]" : "hover:bg-[#f6f6f6]"}`}>
                    <Icon size={18} strokeWidth={1.75} className="mt-px" color="#5f5f5f" aria-hidden />
                    <div className="min-w-0">
                      <div className="truncate text-sm font-medium">{TYPE_LABEL[r.resource_type]}</div>
                      <div className="mt-0.5 truncate text-[13px] text-[#5f5f5f]">{owner.name} · {owner.address}</div>
                      <div className="mt-0.5 truncate text-[13px] text-[#5f5f5f]">
                        {r.capacity ?? <span className="text-[#92400e]">capacity missing</span>}
                        {r.available_until && <> · until {shortTime(r.available_until)}</>}
                        {role === "coordinator" && <> · {owner.phone}</>}
                      </div>
                    </div>
                    <div className="flex flex-col items-end gap-1.5">
                      <span className="font-mono text-xs text-[#6b6b6b]">{r.resource_id}</span>
                      {users.length > 0 ? <Pill tone="blue">For {users.join(", ")}</Pill> : r.confirmed ? <Pill tone="neutral">Free</Pill> : <Pill tone="warn">Lead</Pill>}
                    </div>
                  </button>
                </li>
              );
            })}
          </ul>
        </section>
      ))}
    </div>
  );
}

/* ================= people: who the coordinator already knows and trusts ================= */

function TrustButton({ on, name, onClick }: { on: boolean; name: string; onClick: () => void }) {
  return (
    <button onClick={onClick} aria-pressed={on} aria-label={on ? `Remove trust from ${name}` : `Trust ${name}`} title={on ? "Trusted" : "Mark as trusted"}
      className="grid h-8 w-8 place-items-center rounded-md hover:bg-[#eeeeee] focus-visible:outline-2 focus-visible:outline-[#141414]">
      <Star size={17} strokeWidth={1.75} fill={on ? "#141414" : "none"} color={on ? "#141414" : "#6b6b6b"} aria-hidden />
    </button>
  );
}

function PeopleTable({ data, run, role, trusted, onToggle, selected, onOpen }: {
  data: Dataset; run: MatchRun; role: Role; trusted: Set<string>; onToggle: (id: string) => void; selected: string | null; onOpen: (id: string) => void;
}) {
  const rows = [...data.households].sort((a, b) =>
    Number(trusted.has(b.household_id)) - Number(trusted.has(a.household_id)) || a.name.localeCompare(b.name));
  const offers = (id: string) => [...new Set(data.resources.filter((r) => r.household_id === id).map((r) => TYPE_LABEL[r.resource_type]))];
  const dup = (id: string) => run.duplicates.some((p) => p.earlier === id || p.later === id);
  return (
    <div className="px-3">
      <p className="pb-2 pt-3 text-[13px] text-[#3d3d3d]">
        <span className="tabular-nums font-medium">{trusted.size}</span> trusted of {data.households.length}. Trusted people get a star on the map.
        Trust is your own note: it never changes a match, and no offer counts as confirmed because of it.
      </p>
      <table className="w-full text-left text-[13px]">
        <thead>
          <tr className="text-xs text-[#6b6b6b]">
            <th scope="col" className="py-1.5 pr-2 font-normal">Person</th>
            <th scope="col" className="py-1.5 pr-2 font-normal">Offers</th>
            <th scope="col" className="w-9 py-1.5 text-center font-normal"><span className="sr-only">Trusted</span><Star size={13} strokeWidth={1.75} className="mx-auto" aria-hidden /></th>
          </tr>
        </thead>
        <tbody>
          {rows.map((h) => {
            const o = offers(h.household_id);
            return (
              <tr key={h.household_id} className={`border-t border-[#f0f0f0] align-top ${selected === h.household_id ? "bg-[#eeeeee]" : ""}`}>
                <td className="py-2 pr-2">
                  <button onClick={() => onOpen(h.household_id)} className="text-left focus-visible:outline-2 focus-visible:outline-[#141414]">
                    <span className="block text-sm font-medium">{h.name}</span>
                    <span className="block text-[#5f5f5f]">{h.address}</span>
                    {role === "coordinator" && <span className="block text-[#5f5f5f]">{h.phone}</span>}
                    {dup(h.household_id) && <span className="mt-0.5 block text-xs text-[#92400e]">Possible duplicate</span>}
                  </button>
                </td>
                <td className="py-2 pr-2 text-[#3d3d3d]">{o.length ? o.join(", ") : <span className="text-[#6b6b6b]">—</span>}</td>
                <td className="py-1.5 text-center"><TrustButton on={trusted.has(h.household_id)} name={h.name} onClick={() => onToggle(h.household_id)} /></td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}

/* ================= need detail ================= */

function NeedDetail({ need, result, home, hh, res, role, done, onConfirm }: {
  need: Need; result: NeedResult; home: Household; hh: Map<string, Household>; res: Map<string, Resource>; role: Role;
  done?: string; onConfirm: () => void;
}) {
  const hidden = role === "resident" && need.life_critical;
  const Icon = TYPE_ICON[need.need_type];
  return (
    <article>
      <div className="flex items-center gap-2 text-xs text-[#6b6b6b]">
        <span className="font-mono">{need.need_id}</span>
        {need.life_critical && <span className="font-medium text-[#c4242a]">Life-critical</span>}
        <span className="ml-auto">Reported {shortTime(need.reported_at)}</span>
      </div>
      <h2 className="mt-2 flex items-center gap-2.5 text-xl font-semibold tracking-[-0.01em]">
        <Icon size={20} strokeWidth={1.75} color={need.life_critical ? RED : "#5f5f5f"} aria-hidden />
        {TYPE_LABEL[need.need_type]}
      </h2>
      <p className="mt-1 text-sm text-[#3d3d3d]">{hidden ? "Private: life-critical details are for the coordinator only." : `${home.name} · ${home.address} · zone ${home.zone}`}</p>
      <div className="mt-3"><StatusPill status={result.status} done={done} /></div>

      {hidden ? (
        <p className="mt-6 flex items-center gap-2 rounded-md bg-[#f6f6f6] px-3 py-3 text-sm text-[#3d3d3d]">
          <Lock size={14} strokeWidth={1.75} aria-hidden /> A coordinator is handling this case.
        </p>
      ) : (
        <>
          {role === "coordinator" && (
            <div className="mt-5 flex flex-wrap gap-2">
              {result.status === "confirm" && !done && (
                <button onClick={onConfirm} className="inline-flex h-9 items-center rounded-md bg-[#141414] px-3.5 text-sm font-medium text-white hover:bg-[#2b2b2b] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#141414]">
                  I confirmed this by phone
                </button>
              )}
              <a href={`tel:${home.phone}`} className="inline-flex h-9 items-center gap-2 rounded-md border border-[#d4d4d4] bg-white px-3.5 text-sm hover:bg-[#f6f6f6]">
                <Phone size={14} strokeWidth={1.75} aria-hidden /> Call {home.name.split(" ")[0]}, {home.phone}
              </a>
            </div>
          )}

          <Section title="What they asked for">
            <blockquote className="text-[15px] leading-relaxed">&ldquo;{need.details}&rdquo;</blockquote>
            <p className="mt-1 text-[13px] text-[#6b6b6b]">{result.active_reason}</p>
          </Section>

          {result.handoff && (
            <Section title="Why a person has to decide">
              <ul className="space-y-1.5 rounded-md border border-[#fde68a] bg-[#fffbeb] px-3 py-2.5 text-sm text-[#5c2a07]">
                {result.handoff_reasons.map((r) => <li key={r}>{r}</li>)}
              </ul>
            </Section>
          )}

          {result.options.length > 0 && (
            <Section title="Offers checked" aside={`${result.options.length} checked`}>
              <ul className="divide-y divide-[#f0f0f0] rounded-md border border-[#e6e6e6]">
                {result.options.map((o) => {
                  const r = res.get(o.resource_id)!;
                  return <OptionRow key={o.resource_id} o={o} r={r} owner={hh.get(r.household_id)!} isMatch={o.resource_id === result.match} role={role} />;
                })}
              </ul>
            </Section>
          )}

          <Section title="Plain-words explanation" aside="AI, rewords the result only">
            <Explain need={need} result={result} />
          </Section>

          <Evidence cites={[...result.cites, ...result.options.flatMap((o) => o.cites)]} />
        </>
      )}
    </article>
  );
}

function OptionRow({ o, r, owner, isMatch, role }: { o: Option; r: Resource; owner: Household; isMatch: boolean; role: Role }) {
  const verdict = {
    usable: { label: isMatch ? "Proposed" : "Usable", tone: "pos" as const },
    lead: { label: "Lead only", tone: "warn" as const },
    unclear: { label: "Unclear", tone: "warn" as const },
    not_working: { label: "Not working", tone: "neutral" as const },
    no_room: { label: "No room", tone: "neutral" as const },
  }[o.verdict];
  return (
    <li className="px-3 py-3">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <div className="text-sm font-medium"><span className="font-mono text-[#6b6b6b]">{r.resource_id}</span> {owner.name}</div>
          <div className="truncate text-[13px] text-[#5f5f5f]">{owner.address} · zone {owner.zone}{role === "coordinator" ? ` · ${owner.phone}` : ""}</div>
        </div>
        <Pill tone={verdict.tone}>{verdict.label}</Pill>
      </div>
      <ul className="mt-2 space-y-0.5 text-[13px] text-[#3d3d3d]">
        {o.reasons.map((x) => <li key={x}>{x}</li>)}
        {o.coverage && <li className="font-medium text-[#0a0a0a]">{o.coverage}</li>}
      </ul>
      {r.notes && <p className="mt-1.5 text-[13px] text-[#5f5f5f]">Owner&apos;s note: &ldquo;{r.notes}&rdquo;</p>}
    </li>
  );
}

function Evidence({ cites }: { cites: Cite[] }) {
  const uniq = [...new Map(cites.map((c) => [`${c.file}|${c.id}|${c.field}`, c])).values()];
  return (
    <details className="group mt-6">
      <summary className="flex cursor-pointer list-none items-center gap-2 text-sm font-medium">
        <FileText size={15} strokeWidth={1.75} color="#5f5f5f" aria-hidden /> Evidence used
        <span className="font-normal tabular-nums text-[#6b6b6b]">{uniq.length} fields</span>
        <ChevronDown size={15} strokeWidth={1.75} className="ml-auto text-[#6b6b6b] transition-transform group-open:rotate-180" aria-hidden />
      </summary>
      <table className="mt-2 w-full text-[13px]">
        <thead>
          <tr className="text-left text-xs text-[#6b6b6b]">
            <th className="py-1.5 pr-2 font-normal">Row</th><th className="py-1.5 pr-2 font-normal">Field</th><th className="py-1.5 font-normal">Value</th>
          </tr>
        </thead>
        <tbody>
          {uniq.map((c) => (
            <tr key={`${c.file}|${c.id}|${c.field}`} className="border-t border-[#f0f0f0] align-top">
              <td className="whitespace-nowrap py-1.5 pr-2 font-mono text-xs text-[#5f5f5f]">{c.file.replace(".csv", "")} {c.id}</td>
              <td className="py-1.5 pr-2 font-mono text-xs text-[#5f5f5f]">{c.field}</td>
              <td className="py-1.5">{c.value ?? <span className="text-[#92400e]">missing</span>}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </details>
  );
}

function Explain({ need, result }: { need: Need; result: NeedResult }) {
  const [state, setState] = useState<{ busy: boolean; text?: string; note?: string }>({ busy: false });
  const go = async () => {
    setState({ busy: true });
    try {
      const r = await fetch("/api/explain", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ need, result }),
      });
      const j = await r.json();
      setState({ busy: false, text: j.text, note: j.note });
    } catch {
      setState({ busy: false, note: "Offline: the rule result above is the answer." });
    }
  };
  return (
    <div>
      {state.text && <p className="mb-2 text-sm leading-relaxed">{state.text}</p>}
      {state.note && <p className="mb-2 text-[13px] text-[#5f5f5f]">{state.note}</p>}
      <button onClick={go} disabled={state.busy}
        className="inline-flex h-8 items-center rounded-md bg-[#e5e5e5] px-3 text-[13px] font-medium hover:bg-[#dadada] disabled:opacity-60">
        {state.busy ? "Writing…" : state.text ? "Write it again" : "Explain this match"}
      </button>
    </div>
  );
}

/* ================= household detail ================= */

function HouseholdDetail({ id, data, run, role, onNeed, trusted, onToggleTrust }: { id: string; data: Dataset; run: MatchRun; role: Role; onNeed: (id: string) => void; trusted: boolean; onToggleTrust: () => void }) {
  const h = data.households.find((x) => x.household_id === id)!;
  const zone = data.zones.find((z) => z.zone === h.zone)!;
  const raw = houseStatus(data, run, id);
  const st = HOUSE_STATUS[role === "resident" && raw === "critical" ? "need" : raw];
  const mainAddr = (a: string) => a.split(",")[0].toLowerCase();
  const neighbours = data.households.filter((x) => x.household_id !== id && mainAddr(x.address) === mainAddr(h.address));
  const dup = run.duplicates.find((p) => p.earlier === id || p.later === id);
  const needs = data.needs.filter((n) => n.household_id === id);
  const offers = data.resources.filter((r) => r.household_id === id);
  return (
    <article>
      <div className="flex items-center gap-2 text-xs text-[#6b6b6b]">
        <span className="font-mono">{h.household_id}</span>
        <span className="ml-auto">Registered {shortTime(h.registered_at)}</span>
      </div>
      <h2 className="mt-2 text-xl font-semibold tracking-[-0.01em]">{h.name}</h2>
      <p className="mt-1 text-sm text-[#3d3d3d]">{h.address}</p>
      <button onClick={onToggleTrust} aria-pressed={trusted}
        className={`mt-3 inline-flex h-8 items-center gap-2 rounded-md px-3 text-[13px] font-medium ${trusted ? "bg-[#141414] text-white" : "border border-[#d4d4d4] bg-white text-[#0a0a0a] hover:bg-[#f6f6f6]"}`}>
        <Star size={14} strokeWidth={1.75} fill={trusted ? "#fff" : "none"} aria-hidden /> {trusted ? "Trusted" : "Mark as trusted"}
      </button>
      <div className="mt-3 flex items-center gap-2 text-[13px]">
        <span className="h-3 w-3 rounded-[3px]" style={{ background: st.fill, outline: `1.5px ${st.dash ? "dashed" : "solid"} ${st.stroke}`, outlineOffset: -1.5 }} />
        {st.label}
      </div>

      <dl className="mt-5 grid grid-cols-3 divide-x divide-[#e6e6e6] rounded-lg border border-[#e6e6e6]">
        <div className="px-3 py-2.5"><dt className="text-xs text-[#6b6b6b]">Zone {zone.zone}</dt><dd className="mt-0.5 text-sm font-medium">{zone.power === "off" ? "No power" : "Power on"}</dd></div>
        <div className="px-3 py-2.5"><dt className="text-xs text-[#6b6b6b]">{h.kind === "place" ? "Kind" : "People"}</dt><dd className="mt-0.5 text-sm font-medium tabular-nums">{h.kind === "place" ? "Public place" : h.people ?? "—"}</dd></div>
        <div className="px-3 py-2.5"><dt className="text-xs text-[#6b6b6b]">Phone</dt><dd className="mt-0.5 truncate text-sm font-medium">{role === "coordinator" ? h.phone : "Hidden"}</dd></div>
      </dl>
      {role === "coordinator" && (
        <a href={`tel:${h.phone}`} className="mt-3 inline-flex h-9 items-center gap-2 rounded-md bg-[#141414] px-3.5 text-sm font-medium text-white hover:bg-[#2b2b2b]">
          <Phone size={14} strokeWidth={1.75} aria-hidden /> Call {h.name.split(" ")[0]}
        </a>
      )}

      {dup && (
        <div className="mt-5 rounded-md border border-[#fde68a] bg-[#fffbeb] px-3 py-2.5 text-sm text-[#5c2a07]">
          <div className="font-medium">Possible duplicate registration</div>
          <p className="mt-1">{dup.reason} A person should call before anything is given twice.</p>
        </div>
      )}

      <Section title="Needs" aside={`${needs.length}`}>
        {needs.length === 0 ? <p className="text-[13px] text-[#6b6b6b]">Nothing registered.</p> : (
          <ul className="divide-y divide-[#f0f0f0] rounded-md border border-[#e6e6e6]">
            {needs.map((n) => {
              const r = run.results.get(n.need_id)!;
              const hidden = role === "resident" && n.life_critical;
              const Icon = TYPE_ICON[n.need_type];
              return (
                <li key={n.need_id}>
                  <button onClick={() => onNeed(n.need_id)} className="flex w-full items-center gap-3 px-3 py-2.5 text-left hover:bg-[#f6f6f6]">
                    <Icon size={16} strokeWidth={1.75} color="#5f5f5f" aria-hidden />
                    <div className="min-w-0 flex-1">
                      <div className="text-sm font-medium">{TYPE_LABEL[n.need_type]}</div>
                      <div className="truncate text-[13px] text-[#5f5f5f]">{hidden ? "Private" : n.details}</div>
                    </div>
                    <StatusPill status={r.status} />
                  </button>
                </li>
              );
            })}
          </ul>
        )}
      </Section>

      <Section title="Offers" aside={`${offers.length}`}>
        {offers.length === 0 ? <p className="text-[13px] text-[#6b6b6b]">Nothing offered.</p> : (
          <ul className="divide-y divide-[#f0f0f0] rounded-md border border-[#e6e6e6]">
            {offers.map((r) => {
              const Icon = TYPE_ICON[r.resource_type];
              return (
                <li key={r.resource_id} className="flex items-center gap-3 px-3 py-2.5">
                  <Icon size={16} strokeWidth={1.75} color="#5f5f5f" aria-hidden />
                  <div className="min-w-0 flex-1">
                    <div className="text-sm font-medium">{TYPE_LABEL[r.resource_type]}</div>
                    <div className="truncate text-[13px] text-[#5f5f5f]">{r.capacity ?? "Capacity missing"}{r.notes ? ` · ${r.notes}` : ""}</div>
                  </div>
                  {r.confirmed ? <Pill tone="blue">Confirmed</Pill> : <Pill tone="warn">Not confirmed</Pill>}
                </li>
              );
            })}
          </ul>
        )}
      </Section>

      {neighbours.length > 0 && (
        <Section title="Same building">
          <ul className="space-y-1 text-sm">
            {neighbours.map((x) => <li key={x.household_id}>{x.name} <span className="text-[#5f5f5f]">· {x.address}</span></li>)}
          </ul>
        </Section>
      )}
    </article>
  );
}

/* ================= the map key ================= */

function MapKey({ data, run, place, role, trusted }: { data: Dataset; run: MatchRun; place: Placement; role: Role; trusted: Set<string> }) {
  const counts = new Map<HouseStatus, number>();
  for (const h of data.households) { let s = houseStatus(data, run, h.household_id); if (role === "resident" && s === "critical") s = "need"; counts.set(s, (counts.get(s) ?? 0) + 1); }
  const off = data.zones.filter((z) => z.power === "off");
  return (
    <div className="flex flex-wrap items-center gap-x-5 gap-y-2 border-t border-[#e6e6e6] bg-white px-6 py-3 text-[13px]">
      <h2 className="sr-only">Map key</h2>
      {(Object.keys(HOUSE_STATUS) as HouseStatus[]).filter((k) => counts.get(k)).map((k) => {
        const s = HOUSE_STATUS[k];
        return (
          <span key={k} className="flex items-center gap-2 whitespace-nowrap">
            <svg width="14" height="14" viewBox="0 0 14 14" aria-hidden>
              <rect x="1" y="1" width="12" height="12" rx="2.5" fill={s.fill} stroke={s.fill === "#fff" ? s.stroke : s.fill} strokeWidth="1.5" strokeDasharray={s.dash} />
            </svg>
            {s.label} <span className="tabular-nums text-[#6b6b6b]">{counts.get(k)}</span>
          </span>
        );
      })}
      {trusted.size > 0 && (
        <span className="flex items-center gap-2 whitespace-nowrap">
          <Star size={14} strokeWidth={1.5} fill="#141414" aria-hidden /> Trusted <span className="tabular-nums text-[#6b6b6b]">{trusted.size}</span>
        </span>
      )}
      {off.map((z) => (
        <span key={z.zone} className="flex items-center gap-2 whitespace-nowrap">
          <svg width="22" height="8" aria-hidden><rect y="1" width="22" height="6" rx="3" fill="#141414" /></svg>
          Black street: no power
        </span>
      ))}
      <p className="w-full text-xs text-[#5f5f5f]">
        Linden Hill is fictional; its homes are drawn on real buildings in {place.town} for this demo. {place.attribution}.
      </p>
    </div>
  );
}
