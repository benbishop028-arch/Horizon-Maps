# Run: python3 .github/scripts/cameras/averages_test.py
import unittest
from averages import question, zones
n = lambda i, a, o: dict(type="node", id=i, lat=a, lon=o)
m = lambda i, r, t="node": dict(type=t, ref=i, role=r)
L = [n(1, 52.1, 21.0), n(2, 52.2, 21.1), n(3, 52.3, 21.2), dict(type="relation", id=9, tags=dict(maxspeed="90"), members=[m(1, "from"), m(2, "to"), m(3, "device"), m(7, "section", "way")]),
     dict(type="relation", id=8, tags=dict(name="A9"), members=[m(1, "device"), m(3, "device")]), dict(type="relation", id=7, members=[m(99, "from"), m(2, "to")])]
class T(unittest.TestCase):
    def test_zones(self): self.assertEqual(zones(L + L), [[8, "A9", "", [5210000, 2100000, 5230000, 2120000], [5210000, 2100000, 5230000, 2120000]], [9, "", "90", [5210000, 2100000], [5220000, 2110000]]])
    def test_question(self): self.assertIn("(-60,3,80,10)", question(3, 10))
if __name__ == "__main__": unittest.main()
