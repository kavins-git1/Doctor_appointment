import { assets as img } from "../../assets/assets_frontend/assets.js";

export function photo(d) {
  return d.portrait ? "/api/public/photo/" + d.id : img.profile_pic;
}
