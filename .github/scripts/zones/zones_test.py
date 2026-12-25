# Run: python3 .github/scripts/zones/zones_test.py
import unittest
from zones import for_cars, rings, simpler, zones
g = lambda *p: [dict(lat=a, lon=b) for a, b in p]
A, B, C, D = (50.0, 1.0), (50.1, 1.0), (50.1, 1.2), (50.0, 1.2)
class T(unittest.TestCase):
    def test_rings(self):
        self.assertEqual(len(rings([[A, B], [D, C, B], [D, A]])), 1); self.assertEqual(rings([[A, B], [B, C]]), [], "a gap"); self.assertEqual(len(rings([[A, B, C, A], [A, C, D, A]])), 2)
    def test_simpler(self): self.assertEqual(simpler([A, (50.05, 1.00001), B, C, D, A]), [A, B, C, D, A])
    def test_zones(self):
        way = lambda **t: dict(type="way", tags=dict(boundary="low_emission_zone", **t), geometry=g(A, B, C, D, A))
        rel = dict(type="relation", tags=dict(boundary="low_emission_zone", name="Umweltzone"), members=[dict(type="way", role="outer", geometry=g(A, B, C)), dict(type="way", role="outer", geometry=g(C, D, A)), dict(type="way", role="inner", geometry=g(A, B, C, A)), dict(type="node", role="label")])
        z = zones(dict(elements=[way(), rel, way(name="Later", start_date="2027-05-01"), way(name="Gone", end_date="2025"), way(name="This year", end_date="2026")]), "2026-12-24")
        self.assertEqual([x["n"] for x in z], ["This year", "Umweltzone", ""]); self.assertEqual(z[1]["r"], [[50.0, 1.0, 50.1, 1.0, 50.1, 1.2, 50.0, 1.2, 50.0, 1.0]])
    def test_cars(self):
        for t in ({}, {"motor_vehicle:conditional": "no @ (emissions<euro_4)", "hgv:conditional": "no"}, {"toll:motor_vehicle:conditional": "yes"}, {"access:note": "crit'air>=4; hgv @ crit'air>=3"}, {"name": "Umweltzone"}): self.assertTrue(for_cars(t), t)
        for t in ({"hgv:conditional": "no @ (fuel=diesel)"}, {"goods:conditional": "no"}, {"access:note": "goods,hgv @ crit'air>=5"}, {"name": "LKW-Fahrverbot"}, {"low_emission_zone": "hgv"}, {"name:en": "Central Franchised Bus Low Emission Zone"}): self.assertFalse(for_cars(t), t)
    def test_pieces_and_dates(self):
        w = lambda i, **t: dict(type="way", id=i, tags=dict(boundary="low_emission_zone", **t), geometry=g(A, B, C, D, A))
        rel = dict(type="relation", id=9, tags=dict(boundary="low_emission_zone", name="London"), members=[dict(type="way", ref=1, role="outer", geometry=g(A, B, C, D, A))])
        self.assertEqual([x["n"] for x in zones(dict(elements=[w(1), rel, w(2, name="Soon", opening_date="2027-01-01"), w(3, name="Open", start_date="01/06/2021")]), "2026-12-24")], ["London", "Open"])
unittest.main()
