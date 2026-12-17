#!/usr/bin/env python3
"""Dependency-free semantic tests for CINEBEAT Publishing Contract v1."""
import copy, json, re, unittest
from datetime import datetime
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
BASE=ROOT/"core"/"publishing-contract"/"v1"
EXAMPLES=BASE/"examples"
def read(path):
    with path.open(encoding="utf-8") as f: return json.load(f)
def dt(value):
    if not isinstance(value,str): raise ValueError("date-time must be a string")
    try: datetime.fromisoformat(value.replace("Z","+00:00"))
    except ValueError as e: raise ValueError("invalid ISO-8601 date-time") from e
def no_secrets(value):
    forbidden={"accessToken","refreshToken","clientSecret","client_secret","apiKey","api_key","password","authorization","bearerToken"}
    if isinstance(value,dict):
        for key,item in value.items():
            if key in forbidden: raise ValueError("credential field forbidden")
            no_secrets(item)
    elif isinstance(value,list):
        for item in value: no_secrets(item)
def validate_job(job):
    required={"contractVersion","jobId","createdAt","project","confirmation","rights","destinations"}
    if not isinstance(job,dict) or set(job)!=required: raise ValueError("invalid top-level fields")
    if job["contractVersion"]!=1 or not isinstance(job["jobId"],str) or not job["jobId"]: raise ValueError("invalid version or jobId")
    dt(job["createdAt"])
    if set(job["project"])!={"projectId","projectSchemaVersion"} or job["project"]["projectSchemaVersion"]!=1: raise ValueError("invalid project reference")
    if set(job["confirmation"])!={"action","confirmedAt"} or job["confirmation"]["action"]!="publish_all": raise ValueError("explicit publish_all confirmation required")
    dt(job["confirmation"]["confirmedAt"])
    if set(job["rights"])!={"confirmed","confirmedAt"} or job["rights"]["confirmed"] is not True: raise ValueError("rights confirmation required")
    dt(job["rights"]["confirmedAt"])
    if not isinstance(job["destinations"],list) or not job["destinations"]: raise ValueError("at least one destination required")
    ids,keys=set(),set()
    for d in job["destinations"]:
        required_d={"destinationId","platform","deliveryType","deliveryMode","idempotencyKey","costPolicy","metadata","media"}
        if not required_d.issubset(d): raise ValueError("destination fields missing")
        if d["destinationId"] in ids or d["idempotencyKey"] in keys: raise ValueError("destination and idempotency keys must be unique")
        ids.add(d["destinationId"]); keys.add(d["idempotencyKey"])
        if d["platform"] not in {"youtube","tiktok","instagram","facebook","spotify"}: raise ValueError("unknown platform")
        if d["deliveryMode"] not in {"direct_free","official_handoff","local_export"}: raise ValueError("unknown job delivery mode")
        if d["platform"]!="spotify" and d["deliveryType"]!="social_video": raise ValueError("social platform delivery type mismatch")
        if d["platform"]=="spotify" and d["deliveryType"] not in {"spotify_audio_release","spotify_music_video"}: raise ValueError("Spotify delivery type mismatch")
        policy=d["costPolicy"]
        if set(policy)!={"noMandatoryUserCost","providerPrerequisitesDisclosed","verifiedAt"} or policy["noMandatoryUserCost"] is not True or policy["providerPrerequisitesDisclosed"] is not True: raise ValueError("free-only cost disclosure gate required")
        dt(policy["verifiedAt"])
        if d["deliveryMode"]=="direct_free" and not d.get("accountRef"): raise ValueError("direct delivery requires an authorized account reference")
        if not isinstance(d["media"],list) or not d["media"]: raise ValueError("media references required")
        kinds={m.get("kind") for m in d["media"]}
        if d["deliveryType"]=="social_video" and "video" not in kinds: raise ValueError("social video requires video media")
        if d["deliveryType"]=="spotify_audio_release" and not {"audio","cover_art"}.issubset(kinds): raise ValueError("Spotify audio release requires audio and cover art")
        if d["deliveryType"]=="spotify_music_video" and "video" not in kinds: raise ValueError("Spotify music video requires video media")
        for m in d["media"]:
            if not re.fullmatch(r"[a-f0-9]{64}",m.get("sha256","")): raise ValueError("invalid media digest")
            if not isinstance(m.get("sizeBytes"),int) or m["sizeBytes"]<1: raise ValueError("invalid media size")
    no_secrets(job)
def validate_result(r):
    required={"contractVersion","jobId","destinationId","platform","deliveryType","deliveryMode","status","attemptCount","updatedAt"}
    if not isinstance(r,dict) or not required.issubset(r): raise ValueError("result fields missing")
    if r["contractVersion"]!=1: raise ValueError("unsupported result version")
    if r["deliveryMode"] not in {"direct_free","official_handoff","local_export","unsupported"}: raise ValueError("unknown delivery mode")
    statuses={"queued","uploading","processing","published","preflight_failed","failed_retryable","failed_permanent","requires_user_action","cancelled","handed_off","exported","unsupported"}
    if r["status"] not in statuses: raise ValueError("unknown status")
    if not isinstance(r["attemptCount"],int) or r["attemptCount"]<0: raise ValueError("invalid attempt count")
    dt(r["updatedAt"])
    if r["status"]=="published" and r["deliveryMode"]!="direct_free": raise ValueError("published requires direct_free")
    if r["status"]=="handed_off" and r["deliveryMode"]!="official_handoff": raise ValueError("handed_off requires official_handoff")
    if r["status"]=="exported" and r["deliveryMode"]!="local_export": raise ValueError("exported requires local_export")
    if r["status"]=="unsupported" and r["deliveryMode"]!="unsupported": raise ValueError("unsupported mode mismatch")
    if r["status"]=="failed_retryable" and not r.get("error",{}).get("retryable"): raise ValueError("retryable error required")
    if r["status"]=="failed_permanent" and r.get("error",{}).get("retryable") is not False: raise ValueError("permanent error must not retry")
    no_secrets(r)
class ContractTests(unittest.TestCase):
    def setUp(self):
        self.job=read(EXAMPLES/"valid-publish-job-v1.json")
        self.job_schema=read(BASE/"publishing-job-v1.schema.json")
        self.result_schema=read(BASE/"publishing-result-v1.schema.json")
    def test_schema_versions(self):
        for schema in (self.job_schema,self.result_schema):
            self.assertEqual(schema["$schema"],"https://json-schema.org/draft/2020-12/schema")
            self.assertTrue(schema["$id"].endswith("-v1.schema.json"))
            self.assertEqual(schema["properties"]["contractVersion"]["const"],1)
    def test_valid_job_fixture(self): validate_job(self.job)
    def test_valid_results(self):
        for path in EXAMPLES.glob("result-*-v1.json"): validate_result(read(path))
    def test_requires_explicit_confirmation(self):
        bad=copy.deepcopy(self.job); del bad["confirmation"]
        with self.assertRaises(ValueError): validate_job(bad)
    def test_unique_destination_idempotency(self):
        bad=copy.deepcopy(self.job); bad["destinations"][1]["idempotencyKey"]=bad["destinations"][0]["idempotencyKey"]
        with self.assertRaises(ValueError): validate_job(bad)
    def test_platform_delivery_family(self):
        bad=copy.deepcopy(self.job); bad["destinations"][0]["deliveryType"]="spotify_audio_release"
        with self.assertRaises(ValueError): validate_job(bad)
    def test_requires_free_only_cost_disclosure(self):
        bad=copy.deepcopy(self.job); bad["destinations"][0]["costPolicy"]["noMandatoryUserCost"]=False
        with self.assertRaises(ValueError): validate_job(bad)
    def test_requires_release_audio_and_artwork(self):
        bad=copy.deepcopy(self.job); bad["destinations"][1]["media"]=[bad["destinations"][1]["media"][0]]
        with self.assertRaises(ValueError): validate_job(bad)
    def test_rejects_credentials(self):
        bad=copy.deepcopy(self.job); bad["destinations"][0]["accessToken"]="secret"
        with self.assertRaises(ValueError): validate_job(bad)
    def test_retry_semantics(self):
        bad=read(EXAMPLES/"result-youtube-published-v1.json"); bad["status"]="failed_retryable"
        bad["error"]={"code":"TEMP","message":"temporary","retryable":False}
        with self.assertRaises(ValueError): validate_result(bad)
    def test_partial_success_is_destination_scoped(self):
        outcomes=[read(p) for p in EXAMPLES.glob("result-*-v1.json")]
        self.assertEqual({x["status"] for x in outcomes},{"published","exported"})
        self.assertEqual(len({x["destinationId"] for x in outcomes}),2)

def validate_registry(registry):
    if set(registry)!={"registryVersion","generatedAt","entries"} or registry["registryVersion"]!=1: raise ValueError("invalid registry envelope")
    dt(registry["generatedAt"])
    seen=set()
    for entry in registry["entries"]:
        key=(entry["platform"],entry["deliveryType"])
        if key in seen: raise ValueError("duplicate platform delivery capability")
        seen.add(key)
        if entry["requiresUserSecret"] is not False: raise ValueError("user secrets are forbidden")
        if entry["implementationStatus"]=="verified":
            if entry["freeCostStatus"]!="no_mandatory_user_cost" or not entry["evidence"] or not entry.get("deliveryMode"): raise ValueError("verified capability requires free-cost proof and official evidence")
            for evidence in entry["evidence"]:
                if evidence["sourceType"]!="official_provider_documentation" or not evidence["url"].startswith("https://"): raise ValueError("capability evidence must be official HTTPS documentation")
                dt(evidence["checkedAt"])
        if entry["freeCostStatus"]=="paid_required" and entry["implementationStatus"]=="verified": raise ValueError("paid route cannot be verified as free")
    no_secrets(registry)
def validate_preflight(report):
    required={"contractVersion","jobId","destinationId","platform","deliveryType","checkedAt","status","decision","capabilitySnapshot","checks","reasons"}
    if not required.issubset(report) or report["contractVersion"]!=1: raise ValueError("invalid preflight envelope")
    dt(report["checkedAt"])
    cap=report["capabilitySnapshot"]
    if cap["requiresUserSecret"] is not False: raise ValueError("user secrets are forbidden")
    status,decision=report["status"],report["decision"]
    if status=="ready":
        if decision!="allow_direct" or report.get("resolvedDeliveryMode")!="direct_free": raise ValueError("ready requires direct-free decision")
        if cap["implementationStatus"]!="verified" or cap["freeCostStatus"]!="no_mandatory_user_cost": raise ValueError("ready requires verified no-cost capability")
        if report["reasons"] or any(c["status"]!="pass" for c in report["checks"]): raise ValueError("ready requires passing checks and no reasons")
    elif status=="requires_user_action":
        if decision not in {"handoff","export"}: raise ValueError("user action requires handoff or export")
        expected={"handoff":"official_handoff","export":"local_export"}[decision]
        if report.get("resolvedDeliveryMode")!=expected: raise ValueError("handoff/export mode mismatch")
        if cap["implementationStatus"]!="verified" or cap["freeCostStatus"]!="no_mandatory_user_cost": raise ValueError("handoff/export requires verified free route")
    elif status in {"blocked","unverified"} and decision!="deny": raise ValueError("blocked/unverified preflight must deny")
    no_secrets(report)

class CapabilityPreflightTests(unittest.TestCase):
    def setUp(self):
        self.registry=read(BASE/"provider-capability-registry-v1.json")
        self.registry_schema=read(BASE/"provider-capability-registry-v1.schema.json")
        self.preflight=read(EXAMPLES/"preflight-spotify-audio-unverified-v1.json")
        self.preflight_schema=read(BASE/"publishing-preflight-v1.schema.json")
    def test_capability_registry_schema_version(self):
        self.assertEqual(self.registry_schema["$schema"],"https://json-schema.org/draft/2020-12/schema")
        self.assertEqual(self.registry_schema["properties"]["registryVersion"]["const"],1)
    def test_preflight_schema_version(self):
        self.assertEqual(self.preflight_schema["properties"]["contractVersion"]["const"],1)
    def test_registry_fixture_covers_all_five_platforms_and_spotify_workflows(self):
        validate_registry(self.registry)
        pairs={(e["platform"],e["deliveryType"]) for e in self.registry["entries"]}
        self.assertEqual(pairs,{("youtube","social_video"),("tiktok","social_video"),("instagram","social_video"),("facebook","social_video"),("spotify","spotify_audio_release"),("spotify","spotify_music_video")})
    def test_unimplemented_routes_are_not_advertised_as_ready(self):
        self.assertTrue(all(e["implementationStatus"]=="not_implemented" for e in self.registry["entries"]))
        validate_preflight(self.preflight)
        self.assertEqual(self.preflight["status"],"unverified")
        self.assertEqual(self.preflight["decision"],"deny")
    def test_verified_requires_official_free_evidence(self):
        bad=copy.deepcopy(self.registry); entry=bad["entries"][0]
        entry["implementationStatus"]="verified"; entry["freeCostStatus"]="no_mandatory_user_cost"; entry["deliveryMode"]="direct_free"
        with self.assertRaises(ValueError): validate_registry(bad)
    def test_duplicate_capability_rejected(self):
        bad=copy.deepcopy(self.registry); bad["entries"].append(copy.deepcopy(bad["entries"][0]))
        with self.assertRaises(ValueError): validate_registry(bad)
    def test_ready_is_rejected_without_verified_free_capability(self):
        bad=copy.deepcopy(self.preflight); bad["status"]="ready"; bad["decision"]="allow_direct"; bad["resolvedDeliveryMode"]="direct_free"; bad["reasons"]=[]
        with self.assertRaises(ValueError): validate_preflight(bad)
    def test_blocked_cannot_allow_publish(self):
        bad=copy.deepcopy(self.preflight); bad["status"]="blocked"; bad["decision"]="allow_direct"
        with self.assertRaises(ValueError): validate_preflight(bad)
    def test_handoff_requires_explicit_user_action(self):
        bad=copy.deepcopy(self.preflight); bad["status"]="requires_user_action"; bad["decision"]="handoff"; bad["resolvedDeliveryMode"]="official_handoff"
        with self.assertRaises(ValueError): validate_preflight(bad)
    def test_capability_registry_rejects_user_secret_requirement(self):
        bad=copy.deepcopy(self.registry); bad["entries"][0]["requiresUserSecret"]=True
        with self.assertRaises(ValueError): validate_registry(bad)

if __name__=="__main__": unittest.main()
