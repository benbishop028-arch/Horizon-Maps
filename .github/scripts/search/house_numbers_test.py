"""python3 .github/scripts/search/house_numbers_test.py"""
import json, os, random, sys, unittest
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from house_numbers import COUNTRIES, Estimate, metres, needed, number, tidy


class HouseNumbers(unittest.TestCase):
    def test_tidy(self):
        for cc, a, b in (("US", ("21ST AVENUE", "15813"), ("21st Avenue", "15813")), ("IT", ("VIA DELL'ARCO", "10/A"), ("Via Dell'Arco", "10/A")),
                         ("CA", ("Heather ST", "4875"), ("Heather Street", "4875")), ("CA", ("45th AVE E", "12"), ("45th Avenue E", "12")), ("CA", ("St Clair AVE", "3"), ("St Clair Avenue", "3")),
                         ("CA", ("RUE ST", "0"), None), ("CO", ("KR 57", "38C 30"), ("Carrera 57 # 38C", "30")), ("CO", ("CL 13 CERRO", "7 36"), ("Calle 13 Cerro # 7", "36")),
                         ("BR", ("RUA NOVE DE JULHO", "SN"), None), ("BR", ("RUA A", "0"), None), ("CH", ("Thunstrasse", "126 C"), ("Thunstrasse", "126c")),
                         ("FR", ("Rue X", "12 - 14"), ("Rue X", "12")), ("JP", ("上賀茂西上之段町", "15"), ("上賀茂西上之段町", "15")), ("AU", (None, "3"), None), ("AU", ("DON'S LANE", "3"), ("Don's Lane", "3"))):
            self.assertEqual(tidy(cc, *a), b)

    def test_every_number_left_out_is_found_again(self):
        rnd = random.Random(4)
        for street in range(300):
            la, lo, rows = 5000000 + rnd.randint(-9, 9) * 100000, 100000, []
            n = rnd.choice((1, 2, 1500))
            for k in range(rnd.randint(1, 120)):
                n += rnd.choice((1, 2, 2, 4, 10, 60)); la += rnd.randint(2, 25); lo += rnd.randint(-15, 15)
                rows.append((str(n) + rnd.choice(("", "", "", "", "a")), "", la + (n % 2) * 20, lo))
            rows.sort(); kept = needed(rows); known = {}
            for r in kept: known.setdefault(number(r[0]), r[2:])
            e = Estimate(known); names = {r[0] for r in kept}
            for r in rows:
                if r[0] in names: continue
                self.assertLess(metres(e.at(number(r[0])), r[2:]), 27)

    def test_straight_street_needs_only_a_few(self):
        rows = sorted((str(n), "", 5000000 + n * 8, n % 2 * 20) for n in range(1, 201))
        self.assertLess(len(needed(rows)), 20)

    def test_two_streets_of_one_name_stay_whole(self):
        rows = sorted([(str(n), "", 5000000 + n * 8, 0) for n in range(1, 41)] + [(str(n), "", 5100000 + n * 8, 0) for n in range(1, 41)])
        self.assertEqual(len(needed(rows)), 80)

    def test_flats_are_one_house(self):
        self.assertEqual(len(needed([("12", "", 5000000, 0), ("12", "", 5000003, 2)])), 1)

    def test_every_country_has_a_licence(self):
        s = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "sources.json"), encoding="utf-8"))
        for c in COUNTRIES:
            e = s["overture_addresses_" + c.lower()]; self.assertTrue(e["licence"] and e["credit"] and e["licence_url"].startswith("http"), c)


if __name__ == "__main__": unittest.main()
