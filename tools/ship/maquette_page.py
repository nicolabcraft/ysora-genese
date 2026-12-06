"""Page des trois maquettes (index.html + options.json) pour `boite view`. Usage : python tools/ship/maquette_page.py <dossier des maquettes>
Les images a/, b/, c/ viennent de maquette_interieur.py ; la page ne charge rien d'externe."""
import json
import sys
from pathlib import Path

META = {
    "a": {"nom": "Paquebot colonial",
          "pitch": "Un paquebot de ligne échoué : salon-restaurant, six cabines fermées, classe voyageurs en rangées de sièges, soute à bagages. Chaque pièce se reconnaît tout de suite.",
          "plus": ["32 sièges posés : banquettes du salon, pilotage, rangées de la classe voyageurs", "Six cabines avec lit, table, lampe, porte de sécurité", "Cloisons et portes partout : on lit le plan en entrant"],
          "moins": ["Peu de butin évident hors cabines et soute", "Le plus de cloisons à poser et à tester dans le code"],
          "enterre": "Salon et pilotage sont fermés par leurs cloisons et posés en entier. Si la colline recouvre plus de la moitié du sol d'une pièce, on creuse le volume de la pièce dans le terrain (air dans la coque, roche derrière les vitres) puis on pose tout son mobilier. Jamais de pièce à moitié meublée. Les cabines sont au-dessus, hors de la colline."},
    "b": {"nom": "Vaisseau d'exploration",
          "pitch": "Un navire scientifique, version enrichie : laboratoire, commandement, infirmerie, armurerie à carte, quartiers, salle de communication et bureau du capitaine, sanitaires, réserve, réacteur, atelier avec rover, réfectoire, sas. Vraies chaises Macaw's en bois du Nether (crimson, warped), qui ne brûlent pas.",
          "plus": ["Le plus de matière à fouiller : paillasses, établis, casiers, armurerie", "Douze pièces de natures différentes, de vrais lieux de quête", "Mobilier varié : lits médicaux, machines, rover, globe sur le pont de commandement"],
          "moins": ["Le plus long à construire : beaucoup de blocs spéciaux", "Les sièges sont moins nombreux (13), l'accent est sur les postes de travail"],
          "enterre": "Laboratoire et pont de commandement sont des pièces closes, posées en entier ou creusées en entier dans la colline. L'infirmerie, l'armurerie et les quartiers sont sur le pont haut du même tube : si le nez est pris, ces modules sont remplacés par un seul local creusé (la porte de l'armurerie reste, elle est le repère)."},
    "c": {"nom": "Cargo habité",
          "pitch": "Un cargo où l'on vit : soute centrale haute de trois conteneurs, passerelles, pont roulant, mess, dortoir en hamacs. Moins de pièces, plus de volume.",
          "plus": ["Une vraie soute à ciel ouvert avec échelles, passerelles et grue : le plus spectaculaire en jeu", "Le nez ne porte que le mess, le pilotage et le dortoir : le plus robuste si le nez est enterré", "Peu de cloisons : meilleure lecture à la manivelle, moins de risques de blocage"],
          "moins": ["Moins de pièces fermées (mess, cabine de pilotage, dortoir, machines)", "Pas de cabines individuelles : le dortoir est un grand local"],
          "enterre": "Les grands volumes sont dans le tronçon arrière (soute, passerelles), qui ne s'enterre pas dans la colline du nez. Au nez, le mess et la cabine de pilotage sont fermés par cloisons : enterrés, on les creuse dans le terrain et on les pose en entier, ou on condamne la porte et le dortoir seul reste accessible par l'escalier."},
}
VIEWS = [("plan_bas", "Plan du pont bas"), ("plan_haut", "Plan du pont haut"), ("iso_bas_avant", "Pont bas, tronçon avant"), ("iso_bas_arriere", "Pont bas, tronçon arrière"),
         ("iso_haut_avant", "Pont haut, tronçon avant"), ("iso_haut_arriere", "Pont haut, tronçon arrière"), ("coupe", "Coupe")]


def main():
    out = Path(sys.argv[1])
    opts = []
    for k in (sys.argv[2] if len(sys.argv) > 2 else "abc"):
        pieces = json.loads((out / k / "pieces.json").read_text(encoding="utf-8"))
        rooms = [f'{r["nom"]} ({r["piece"]}, pont {r["pont"]})' for r in pieces["pieces"]]
        opts.append({"id": k.upper(), "dossier": k, "fichier": f"{k}/plan_bas.png", "nom": META[k]["nom"], "pitch": META[k]["pitch"], "plus": META[k]["plus"], "moins": META[k]["moins"],
                     "nez_enterre": META[k]["enterre"], "pieces": rooms, "comptes": pieces["comptes"]})
    (out / "options.json").write_text(json.dumps({"titre": "Intérieur de la Méridienne : trois propositions", "options": opts}, ensure_ascii=False, indent=1), encoding="utf-8")
    from PIL import Image
    for o in opts:
        for v, _ in VIEWS:
            Image.open(out / o["dossier"] / f"{v}.png").convert("RGB").save(out / o["dossier"] / f"{v}.jpg", quality=84, optimize=True)
    cards = ""
    for o in opts:
        lis = lambda items: "".join(f"<li>{i}</li>" for i in items)
        counts = ", ".join(f"{v} {k}" for k, v in sorted(o["comptes"].items()) if k not in ("lampe cassee", "lampe allumee"))
        cards += f'''<article class="card stack" data-opt="{o['dossier']}"><h3>{o['id']} : {o['nom']}</h3><p class="muted">{o['pitch']}</p>
<div class="stack"><b>Pour</b><ul>{lis(o['plus'])}</ul><b>Contre</b><ul>{lis(o['moins'])}</ul></div>
<details><summary>Pièces ({len(o['pieces'])})</summary><ul>{lis(o['pieces'])}</ul></details>
<details><summary>Si le nez est enterré</summary><p>{o['nez_enterre']}</p></details><p class="subtle">{counts}</p></article>'''
    def imgs(o):
        return "".join('<img alt="%s, %s" data-v="%s" src="%s/%s.jpg"%s>' % (o["nom"], label, v, o["dossier"], v, "" if i == 0 else " hidden") for i, (v, label) in enumerate(VIEWS))

    figs = "".join('<figure data-opt="%s"><figcaption><b>%s</b> %s</figcaption>%s</figure>' % (o["dossier"], o["id"], o["nom"], imgs(o)) for o in opts)
    buttons = "".join(f'<button type="button" data-view="{v}" aria-pressed="{"true" if i == 0 else "false"}">{label}</button>' for i, (v, label) in enumerate(VIEWS))
    html = f'''<style>
.views {{ display:flex; flex-wrap:wrap; gap:4px; margin-bottom:12px }}
.side {{ display:grid; grid-template-columns:1fr; gap:12px }}
.side figure {{ margin:0 }} .side img {{ width:100%; height:auto; display:block; border:1px solid var(--color-border); border-radius:var(--radius-md) }}
.side img[hidden] {{ display:none }}
.side figcaption {{ margin-bottom:4px }}
.cards {{ display:grid; grid-template-columns:repeat(auto-fit,minmax(240px,1fr)); gap:12px; margin-top:16px }}
.cards ul {{ margin:4px 0 8px; padding-left:18px }}
</style>
<div class="views segmented" role="group" aria-label="Vue">{buttons}</div>
<div class="side" id="side">{figs}</div>
<p class="muted" id="hint">Nez à droite sur les plans. Les rendus montrent les vrais blocs, coque ouverte côté caméra.</p>
<div class="cards">{cards}</div>
<script>
const buttons = document.querySelectorAll('.views button');
function show(view) {{
  buttons.forEach(b => b.setAttribute('aria-pressed', b.dataset.view === view ? 'true' : 'false'));
  document.querySelectorAll('#side img').forEach(i => i.hidden = i.dataset.v !== view);
}}
buttons.forEach(b => b.addEventListener('click', () => show(b.dataset.view)));
</script>'''
    (out / "index.html").write_text(html, encoding="utf-8")
    print("index.html ecrit")


if __name__ == "__main__":
    main()
