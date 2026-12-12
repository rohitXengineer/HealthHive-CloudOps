"""Run only against the disposable local CI stack."""
import requests

http = requests.Session()
base = "http://127.0.0.1:8085/api"

def mutate(method, path, **kwargs):
    token = http.get(base+"/csrf", timeout=10).json()["token"]
    return http.request(method, base+path, headers={"X-CSRF-TOKEN":token}, timeout=10, **kwargs)

assert http.get(base+"/patients",timeout=10).status_code == 401
assert mutate("POST","/auth/login",data={"email":"sample@example.org","password":"sample-test"}).status_code == 204
result=mutate("POST","/patients",json={"name":"Test","condition":"Sample","notes":"","age":25})
assert result.status_code == 201
row=result.json()
url="/patients/"+str(row["id"])
assert mutate("PUT",url,json={**row,"age":26}).json()["revision"] == 1
assert mutate("DELETE",url+"?revision=1").status_code == 204
assert mutate("POST","/auth/logout").status_code == 204
assert http.get(base+"/patients",timeout=10).status_code == 401
