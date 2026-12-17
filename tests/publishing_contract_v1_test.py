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
if __name__=="__main__": unittest.main()
