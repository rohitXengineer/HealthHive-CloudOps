import axios from "axios";

const api = axios.create({baseURL: "/api", timeout: 15000});
api.interceptors.request.use(async config => {
  if (config.method !== "get") {
    const {data} = await axios.get("/api/csrf", {timeout: 10000});
    config.headers["X-CSRF-TOKEN"] = data.token;
  }
  return config;
});
api.interceptors.response.use(response => response, error => {
  if ([401,403].includes(error.response?.status)) window.dispatchEvent(new Event("session-ended"));
  return Promise.reject(error);
});
export default api;
