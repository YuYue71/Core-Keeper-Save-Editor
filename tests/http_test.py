"""End-to-end HTTP checks against isolated, synthetic saves only."""
import json
import pathlib
import subprocess
import tempfile
import shutil
import urllib.error
import urllib.request

home = pathlib.Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory(prefix="ck-http-") as temporary:
    account = pathlib.Path(temporary) / "account"
    (account / "saves").mkdir(parents=True)
    (account / "worldinfos").mkdir()
    app_home = pathlib.Path(temporary) / "app"
    shutil.copytree(home / "web", app_home / "web")
    character = {"version":18,"characterType":0,"coinAmount":10,"skills":[{"skillID":0,"value":1}],"skillTalentTreeDatas":[],"collectedSouls":[],"disabledSoulPowers":[],"hasUnlockedSouls":False,"inventory":[],"inventoryObjectNames":[],"inventoryAuxData":[],"lockedObjects":[],"conditionsList":[]}
    talent_id = {"m_low":7589906886831353903,"m_high":-7349554998440607813}
    encoded_talent = json.dumps({"petTalentID":talent_id,"Points":1}).replace('"','\\"')
    character.update(inventory=[{"objectID":100,"amount":200,"variation":0}],inventoryObjectNames=["Pet"],lockedObjects=[False],inventoryAuxData=[{"index":7,"data":json.dumps({"prefabs":[{"types":[{"data":[encoded_talent]*9}]}]})}])
    character["lastActiveSession"] = {"Value":{"x":1,"y":2,"z":3,"w":4}}
    character.update(health=100,maxHealth=100)
    (account / "saves" / "0.json").write_text(json.dumps(character), encoding="utf-8")
    character["skills"] = [{"skillID":1,"value":5}]
    (account / "saves" / "1.json").write_text(json.dumps(character), encoding="utf-8")
    world = account / "worldinfos" / "0.worldinfo"
    original = b'{ "version":1, "name":"Fixture", "mode":2, "unknown":9007199254740993 }\r\n'
    world.write_bytes(original)
    process = subprocess.Popen(["java", "--add-modules", "jdk.httpserver", "-jar", str(home / "CoreKeeperEditor.jar"), "--home", str(app_home), "--root", str(account), "--no-browser"], stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, encoding="utf-8")
    checks = 0

    def verify(condition, message):
        global checks
        checks += 1
        assert condition, message

    try:
        line = process.stdout.readline().strip()
        assert line.startswith("READY "), line
        address, token = line[6:].split("/#")

        def request(path, body=None, headers=None, expected=200):
            actual_headers = {"X-Session-Token": token, "Content-Type": "application/json"}
            actual_headers.update(headers or {})
            payload = None if body is None else json.dumps(body).encode()
            req = urllib.request.Request(address + path, data=payload, headers=actual_headers)
            try:
                response = urllib.request.urlopen(req, timeout=10)
            except urllib.error.HTTPError as error:
                response = error
            verify(response.code == expected, f"{path}: HTTP {response.code}, expected {expected}")
            return response.read(), response.headers

        raw, headers = request("/")
        verify("Core Keeper" in raw.decode(), "frontend served")
        verify("frame-ancestors 'none'" in headers["Content-Security-Policy"], "CSP")
        request("/app.js")
        request("/features.js")
        request("/style.css")
        raw,_ = request("/i18n.js")
        verify(b"UI_TEXT" in raw, "local translations served")
        raw,_ = request("/names.js")
        verify(b"GAME_NAMES" in raw, "readable game names served")
        raw,_ = request("/api/preferences")
        verify(json.loads(raw) == {}, "new installation has no personal preferences")
        request("/api/preferences", {"language":"en"})
        request("/api/root", {"root":str(account)})
        raw,_ = request("/api/preferences")
        settings=json.loads(raw)
        verify(settings["language"] == "en" and pathlib.Path(settings["root"]) == account, "language and root preferences coexist")
        request("/api/preferences", {"language":"unsupported"},expected=400)
        request("/api/catalog", headers={"X-Session-Token": "invalid"}, expected=403)
        request("/api/catalog", headers={"Origin": "https://unrelated.example"}, expected=403)
        request("/api/catalog", headers={"Host": "unrelated.example"}, expected=403)
        request("/src/Main.java", expected=404)
        request("/api/open", {"id": "../prefs.json"}, expected=400)
        raw, _ = request("/api/catalog")
        verify(len(json.loads(raw)["files"]) == 3, "account catalog")
        raw, _ = request("/api/open", {"id": "worldinfos/0.worldinfo"})
        doc = json.loads(raw)
        raw, _ = request("/api/edit", {"revision": doc["revision"], "edits": [{"path": "/mode", "raw": "0"}]})
        edited = json.loads(raw)
        verify(edited["changeCount"] == 1, "draft recorded")
        request("/api/edit", {"revision": doc["revision"], "edits": [{"path": "/mode", "raw": "1"}]}, expected=400)
        raw, _ = request("/api/save", {"revision": edited["revision"], "apply": False})
        exported = pathlib.Path(json.loads(raw)["path"])
        verify(exported.read_bytes() == original.replace(b'"mode":2', b'"mode":0'), "export exact patch")
        verify(world.read_bytes() == original, "source untouched by export")
        exported.unlink()
        request("/api/reset", {"revision":edited["revision"],"path":""})
        raw,_ = request("/api/open", {"id":"saves/0.json"})
        doc = json.loads(raw)
        raw,_ = request("/api/options")
        verify(len(json.loads(raw)["samples"]) == 2, "shared skill templates")
        raw,_ = request("/api/operate", {"revision":doc["revision"],"operation":{"action":"skill","id":1,"value":777}})
        doc = json.loads(raw)
        verify(any(r["path"]=="/skills/1/value" and r["raw"]=="777" for r in doc["rows"]), "missing skill API insertion")
        raw,_ = request("/api/options")
        options = json.loads(raw)
        verify(len(options["petTalentOptions"]) == 37, "verified talent catalog served")
        pet = options["pets"][0]
        group = pet["talents"][0]
        operation = {"action":"pet-talent","slot":0,"key":group["key"],"mode":"add","id":options["petTalentOptions"][1]["id"],"points":1,"experimental":True}
        raw,_ = request("/api/operate", {"revision":doc["revision"],"operation":operation})
        doc = json.loads(raw)
        raw,_ = request("/api/options")
        verify(len(json.loads(raw)["pets"][0]["talents"][0]["entries"]) == 10, "tenth talent exposed after append")
        verify(doc["inventoryReload"] is True, "pet change requires character inventory reimport")
        operation.update(mode="edit",index=9,points=0)
        raw,_ = request("/api/operate", {"revision":doc["revision"],"operation":operation})
        doc = json.loads(raw)
        raw,_ = request("/api/options")
        verify(json.loads(raw)["pets"][0]["talents"][0]["entries"][9]["points"] == 0, "extra talent deactivated")
        operation.update(mode="remove",index=0)
        request("/api/operate", {"revision":doc["revision"],"operation":operation},expected=400)
        operation.update(index=9)
        raw,_ = request("/api/operate", {"revision":doc["revision"],"operation":operation})
        doc = json.loads(raw)
        raw,_ = request("/api/reset", {"revision":doc["revision"],"path":"/inventoryAuxData"})
        doc = json.loads(raw)
        verify(doc["inventoryReload"] is False, "reverting pet change restores original inventory session marker")
        add={**operation,"mode":"add","points":1}
        raw,_ = request("/api/operate", {"revision":doc["revision"],"operation":{"action":"multi","experimental":True,"operations":[add,add]}})
        doc=json.loads(raw)
        raw,_ = request("/api/options")
        verify(len(json.loads(raw)["pets"][0]["talents"][0]["entries"]) == 11, "bulk pet additions committed together")
        request("/api/operate", {"revision":doc["revision"],"operation":{"action":"multi","experimental":True,"operations":[add,{**add,"id":'{"m_low":1,"m_high":2}'}]}},expected=400)
        raw,_ = request("/api/options")
        verify(len(json.loads(raw)["pets"][0]["talents"][0]["entries"]) == 11, "invalid bulk request leaves draft intact")
        for removed in ["preset", "preset-apply", "batch-preview", "batch-save"]:
            request("/api/"+removed, {}, expected=404)
        request("/api/compare", expected=405)
        request("/api/operate", {"revision":doc["revision"],"operation":{"action":"item","mode":"set","slot":0}}, expected=400)
        request("/api/edit", {"revision":doc["revision"],"edits":[{"path":"/characterType","raw":"2"}]}, expected=400)
        request("/api/edit", {"revision":doc["revision"],"edits":[{"path":"/maxHealth","raw":"200"}]}, expected=400)
        request("/api/quit", {})
        process.wait(timeout=10)
        verify(process.returncode == 0, "clean shutdown")
        print(f"PASS {checks} HTTP checks")
    finally:
        if process.poll() is None:
            process.terminate()
            process.wait(timeout=10)
