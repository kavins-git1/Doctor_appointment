export const go = (p) => (location.hash = "#" + p);
export const page = () => location.hash.slice(1) || "home";
