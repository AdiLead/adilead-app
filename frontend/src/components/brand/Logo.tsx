/**
 * The AdiLead logo, traced from Rohit's original artwork. The same shapes are saved as files in
 * `public/brand` and in the backend's `static/images`; Logo.test.ts checks that they match.
 */

const BLUE = "#015FFD";
const GREEN = "#059141";
const GOLD = "#D7B52E";
const INK = { light: "#000000", dark: "#FFFFFF" };

const HEIGHT = 293;
const WIDTH = { full: 1182, symbol: 384 };

const SYMBOL = {
  letter:
    "M191.9 0.3L278 205.7L359.5 148.8L344.2 208.3L261.6 269.8L191.9 102.8L122.3 269.8L39.7 208.3L24.4 148.8L105.9 205.7Z",
  wings:
    "M0.9 57.5L112.3 137.7L97.8 175.1L17.9 118ZM383 57.5L271.6 137.7L286.1 175.1L366 118Z",
  diamond: "M191.9 162.6L224.1 234.3L191.9 292.5L159.8 234.3Z",
};
const WORDMARK = {
  adi:
    "M426.1 225.3L482.1 70.8L514.4 70.8L570.4 225.3L537.1 225.3L526.2 192.6L470.1 192.6L459.6 225.3ZM477.3 167.5L518.6 167.5L497.6 106.4ZM615.5 228.1C585.6 228.1 568.6 197.9 568.6 168.2C568.6 137.6 586.4 111.1 615.2 111.1C629.5 111.1 637.1 117.1 646.7 127.1L646.7 72.6L677 72.6L677 225.3L648.4 225.3L648.4 208.6C640.3 222.8 629 228.1 615.5 228.1ZM622.4 202.5C639.8 202.5 647.3 186.3 647.3 169C647.3 151.8 638.3 135.7 623.3 135.7C606.4 135.7 598.4 151.7 598.4 168.4C598.4 183.9 605.3 202.5 622.4 202.5ZM694.2 113.2L724.2 113.2L724.2 225.3L694.2 225.3Z",
  lead:
    "M743.8 72.6L775.1 72.6L775.1 198.1L844.7 198.1L844.7 225.3L743.8 225.3ZM902.3 228.2C870.3 228.2 848.5 201.9 848.5 169.6C848.5 136.8 870.4 111 902 111C933.9 111 954.6 135.5 954.6 167.8C954.6 171.2 954.5 173.2 954.8 176.5L877.3 176.5C877.9 191.6 887.4 205.3 902.9 205.3C912.8 205.3 920.2 200.8 924.4 191.3L952.7 192.3C946.6 216.2 926.2 228.2 902.3 228.2ZM877.9 157.6L925.3 157.6C924.4 144.1 916 133.1 902.5 133.1C888.4 133.1 878.7 143.5 877.9 157.6ZM996.6 228C976.9 228 962.6 212.4 962.6 193.7C962.6 175.8 974.3 166 989.8 161.6C1001 158.4 1011 158.1 1022.4 155.6C1028.3 154.4 1032.3 152.3 1032.3 146.4C1032.3 134.4 1022 132.1 1011.8 132.1C1001.9 132.1 994.3 138.4 993 148L967 148C969.2 121.7 991.2 111.2 1014.7 111.2C1043.4 111.2 1060.8 124 1060.8 151.1L1060.8 200C1060.8 209.7 1062.4 216.4 1065.7 225.3L1036.5 225.3L1033.5 211.6C1023.5 225.7 1011.7 228 996.6 228ZM1032.2 170.8C1020.7 175.2 1013.2 174.6 1001.6 178.3C995.7 180.2 991 185.6 991 192C991 199.9 998.1 206 1005.3 206C1019.4 206 1032.2 199.7 1032.2 184.2ZM1120.9 228C1090 228 1072.8 199.9 1072.8 169.2C1072.8 138.7 1090.1 111.2 1119.6 111.2C1133.3 111.2 1142.1 116.7 1151.4 127.1L1151.4 72.6L1180.9 72.6L1180.9 225.3L1153.3 225.3L1153.3 208.8C1144.6 221.8 1135.4 228 1120.9 228ZM1125.5 202.5C1146.4 202.5 1152.1 183.9 1152.1 168.1C1152.1 150 1142.2 135.8 1127.1 135.8C1109.3 135.8 1103 153.8 1103 171C1103 185.3 1111.4 202.5 1125.5 202.5Z",
};

type LogoProps = {
  /** "symbol" is the winged A alone, for narrow spaces. */
  variant?: "full" | "symbol";
  /** The background the logo sits on. "dark" turns only the black "Adi" letters white. */
  background?: "light" | "dark";
  /** Height in pixels. The width follows from the artwork, so the logo never shifts the layout. */
  height: number;
  className?: string;
};

export function Logo({ variant = "full", background = "light", height, className }: LogoProps) {
  const width = WIDTH[variant];
  return (
    <svg
      xmlns="http://www.w3.org/2000/svg"
      viewBox={`0 0 ${width} ${HEIGHT}`}
      width={Math.round((height * width) / HEIGHT)}
      height={height}
      role="img"
      aria-label="AdiLead"
      className={className ? `shrink-0 ${className}` : "shrink-0"}
    >
      <path fill={BLUE} d={SYMBOL.letter} />
      <path fill={GREEN} d={SYMBOL.wings} />
      <path fill={GOLD} d={SYMBOL.diamond} />
      {variant === "full" ? (
        <>
          <path fill={INK[background]} d={WORDMARK.adi} />
          <path fill={GREEN} d={WORDMARK.lead} />
          <circle fill={GOLD} cx="708.6" cy="82.1" r="19.1" />
        </>
      ) : null}
    </svg>
  );
}
