import { readFileSync } from "node:fs";
import path from "node:path";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { Logo } from "./Logo";

const FRONTEND = path.resolve(__dirname, "../../..");
const PUBLIC = path.join(FRONTEND, "public/brand");
const BACKEND_LOGO = path.join(FRONTEND, "../backend/src/main/resources/static/images/adilead-logo.svg");

const render = (props: Parameters<typeof Logo>[0]) => renderToStaticMarkup(createElement(Logo, props));

/** Every shape with its colour, in drawing order. */
function shapes(svg: string) {
  return [...svg.matchAll(/<(path|circle) ([^>]*?)\/?>/g)].map((m) => `${m[1]} ${m[2].trim()}`);
}

describe("Logo", () => {
  it("has an accessible name", () => {
    expect(render({ height: 32 })).toContain('role="img" aria-label="AdiLead"');
    expect(render({ height: 32, variant: "symbol" })).toContain('role="img" aria-label="AdiLead"');
  });

  it("sets both sizes from the artwork so it cannot stretch or shift the layout", () => {
    expect(render({ height: 293 })).toContain('viewBox="0 0 1182 293" width="1182" height="293"');
    expect(render({ height: 30 })).toContain('width="121" height="30"');
    expect(render({ height: 293, variant: "symbol" })).toContain('viewBox="0 0 384 293" width="384" height="293"');
  });

  it("changes only the black letters on a dark background", () => {
    const light = shapes(render({ height: 32 }));
    const dark = shapes(render({ height: 32, background: "dark" }));
    const changed = light.flatMap((s, i) => (s === dark[i] ? [] : [i]));
    expect(changed).toHaveLength(1);
    expect(dark[changed[0]]).toBe(light[changed[0]].replace("#000000", "#FFFFFF"));
  });

  it("matches the saved logo files", () => {
    const file = (p: string) => shapes(readFileSync(p, "utf8"));
    const full = shapes(render({ height: 32 }));
    expect(full).toHaveLength(6);
    expect(file(path.join(PUBLIC, "adilead-logo.svg"))).toEqual(full);
    expect(file(BACKEND_LOGO)).toEqual(full);
    expect(file(path.join(PUBLIC, "adilead-logo-dark.svg"))).toEqual(
      shapes(render({ height: 32, background: "dark" })),
    );
    expect(file(path.join(PUBLIC, "adilead-symbol.svg"))).toEqual(shapes(render({ height: 32, variant: "symbol" })));
  });
});
