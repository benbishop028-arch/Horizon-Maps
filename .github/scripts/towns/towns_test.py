# Run: python3 .github/scripts/towns/towns_test.py
import base64, gzip, unittest
from towns import N, pack, tidy, tx, ty, varint
class T(unittest.TestCase):
    def test_varint(self): self.assertEqual([varint(1), varint(127), varint(2048)], [b"\x01", b"\x7f", b"\x80\x10"])
    def test_tidy(self): self.assertEqual([tidy("London Borough of Camden", "GB"), tidy("City of Leeds", "GB"), tidy("City of London", "GB"), tidy("Mbombela Local Municipality", "ZA"), tidy("City of Moe", "AU"), tidy("Rebild Kommune", "DK"), tidy("77", "QA")], ["Camden", "Leeds", "London", "Mbombela", "City of Moe", "Rebild", ""])
    def test_square(self): self.assertEqual((int(tx(-1.4043)), int(ty(50.9045))), (127, 85))
    # (TownsTest.kt reads this same file: two towns side by side in the north, none in the south)
    def test_file(self):
        b = pack(["Aston", "Łódź"], [[(1000, 1), (N - 1000, 2)]] * 1000 + [[(N, 0)]] * (N - 1000))
        self.assertEqual(gzip.decompress(b), gzip.decompress(base64.b64decode(open(__file__.replace("towns_test.py", "sample.txt")).read())))
if __name__ == "__main__": unittest.main()
