// Le stesse montagne restano visibili cambiando città. Solo cielo e luce seguono il ciclo giorno/notte.
export function Landscape({ day }: { day: boolean }) {
  return (
    <svg
      className="landscape"
      viewBox="0 0 1100 300"
      preserveAspectRatio="xMaxYMax slice"
      aria-hidden="true"
    >
      <defs>
        <linearGradient id="sky" x2="0" y2="1">
          <stop stopColor={day ? "#65baf8" : "#425da4"} />
          <stop offset=".49" stopColor={day ? "#bce3ff" : "#a7b3ed"} />
          <stop offset=".7" stopColor={day ? "#fff5ce" : "#ffcebb"} />
        </linearGradient>
        <linearGradient id="lake" x2="0" y2="1">
          <stop stopColor="#e9eaff" />
          <stop offset="1" stopColor="#579bd8" />
        </linearGradient>
        <linearGradient id="mist">
          <stop stopColor="#e1f1ff" />
          <stop offset=".39" stopColor="#dcedff" />
          <stop offset=".63" stopColor="#c6e4ff" stopOpacity="0" />
        </linearGradient>
        <linearGradient id="ridge" x2=".4" y2="1">
          <stop stopColor="#4867ad" />
          <stop offset="1" stopColor="#8caee0" />
        </linearGradient>
        <path
          id="pine"
          d="M0 0l-5-10h-10l9-15h-6l8-16h-5l7-16h-4l6-24 6 24h-4l7 16h-5l8 16h-6l9 15h-10L4 0Z"
        />
        <mask id="crescent">
          <rect width="100%" height="100%" fill="white" />
          {!day && <circle cx="859" cy="58" r="30" />}
        </mask>
      </defs>

      <path fill="url(#sky)" d="M0 0H1100V300H0Z" />
      {!day &&
        Array.from({ length: 60 }, (_, i) => (
          <circle
            key={i}
            cx={500 + ((i * 137) % 600)}
            cy={8 + ((i * i * 31) % 114)}
            r={i % 4 === 0 ? 1.5 : 0.85}
            fill="white"
            opacity=".8"
          />
        ))}

      <g className="orb">
        {[86, 62, 47].map((r) => (
          <circle key={r} cx="840" cy="75" r={r} fill="#fff9cd" opacity=".09" />
        ))}
        <circle
          cx="840"
          cy="75"
          r="34"
          fill={day ? "#ffde70" : "#fff9de"}
          mask="url(#crescent)"
        />
      </g>
      <g fill="white" opacity=".38">
        <path d="M402 102q28-6 55-5q17-16 37-11q32-32 78 2q34-4 42 7l73 7Z" />
        <path d="M890 106l48-7q13-8 26-7q27-31 63-8q19-6 38 9l35 2v11Z" />
        <path d="M670 138l105-12 75 13Z" />
      </g>
      <path
        fill="#9eaedf"
        d="M330 221L545 120 628 143 713 113 765 152 790 144 851 176 944 125 1100 158V239H330Z"
      />
      <path
        fill="url(#ridge)"
        d="M290 236L500 111 564 136 615 96 628 99 656 75 683 104 690 103 742 154 761 151 820 188 856 193 930 149 971 120 988 121 1031 77 1100 115V235Z"
      />
      <path
        fill="#e1ecff"
        d="M531 163L615 96 628 99 656 75 683 104 690 103 742 154 691 124 679 127 657 99 646 127 650 96 609 139 621 114 581 140 587 132Z M906 168L971 120 988 121 1031 77 1100 115 1045 100 1061 120 1030 91 1001 142 1007 113 979 139 970 133Z"
      />
      <path
        fill="#425e9e"
        opacity=".65"
        d="M656 75L683 104 690 103 742 154 761 151 820 188 739 170 712 149 711 161 668 119Z M1031 77L1100 115V180L1041 136Z"
      />
      <path
        fill="#547bb6"
        d="M300 226V160L512 131 624 177 656 171 712 192 760 194 834 218 910 173 1100 129V237Z"
      />
      <path
        fill="#345a94"
        d="M370 222L455 138 650 200 706 204 800 228 926 193 1100 117V237H370Z"
      />

      <path fill="url(#lake)" d="M0 224H1100V300H0Z" />
      <path
        fill="#fff7db"
        opacity=".6"
        d="M814 227h55l-42 4 58 3-76 3 48 4-23 4 51 3-97 2 28-5-17-2 23-5-29-4 43-3Z"
      />
      {Array.from({ length: 48 }, (_, i) => (
        <path
          key={i}
          stroke="#fff"
          opacity=".44"
          d={`M${570 + ((i * 123) % 451)} ${227 + ((i * i * 13) % 76)}h${9 + (i % 7) * 7}`}
        />
      ))}
      <path
        fill="#275185"
        d="M300 171L572 196 778 237 551 240 300 283Z M1100 150L881 232H1100Z"
      />

      {[0, 1, 2].map((layer) => (
        <g key={layer} fill={["#275185", "#163c6d", "#0d2b52"][layer]}>
          {Array.from({ length: 155 }, (_, i) => {
            const right = i % 2 === 0;
            const distance = i / 155;
            const x = right
              ? 1100 - distance * (220 - layer * 58)
              : 410 + distance * (350 - layer * 62);
            const y =
              (right ? 152 : 168) +
              distance * (right ? 80 : 68) +
              layer * 48 -
              3;
            const size =
              (1 - distance) *
                (0.3 + ((i * 37) % 29) / 45) *
                (0.56 + layer * 0.54) +
              0.06;

            return (
              <use
                key={i}
                href="#pine"
                transform={`translate(${x} ${y}) scale(${size})`}
              />
            );
          })}
          {layer === 1 && (
            <path d="M390 195L724 283 505 300H390Z M1100 186L920 278 1100 290Z" />
          )}
          {layer === 2 && (
            <path d="M400 227L672 300H400Z M1100 222L958 300H1100Z" />
          )}
        </g>
      ))}

      <path fill="url(#mist)" d="M0 0H1100V300H0Z" />
    </svg>
  );
}
