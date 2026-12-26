"""Run against a fresh local bookstore instance and synthetic database."""
import argparse, http.cookiejar, re, urllib.parse, urllib.request, urllib.error
import unittest

class ShopJourney(unittest.TestCase):
    def setUp(self):
        self.client=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
    def request(self,path,fields=None,expected=200):
        req=urllib.request.Request(BASE+path,data=urllib.parse.urlencode(fields).encode() if fields is not None else None)
        try:
            with self.client.open(req,timeout=10) as response:
                self.assertEqual(response.status,expected)
                return response.read().decode()
        except urllib.error.HTTPError as error:
            self.assertEqual(error.code,expected)
            return error.read().decode()
    def token(self, path):
        body=self.request(path)
        return re.search(r'name="csrf" value="([^"]+)"',body)[1]
    def login(self,password="Synthetic-Bookshop-123",expected=200):
        token=self.token("/login")
        return self.request("/login",{"name":"review-shop","pass":password,"csrf":token},expected)
    def test_catalog(self):
        self.assertIn("Business",self.request("/shop"))
        self.assertIn("Leadership: Theory and Practice",self.request("/shop?category=Business"))
        detail=self.request("/book?id=B1")
        self.assertIn("Leadership: Theory and Practice",detail)
        self.assertIn("5000 MMK",detail)
        self.assertIn("cover-B1.svg",detail)
        self.assertIn("<svg",self.request("/covers/cover-B1.svg"))
    def test_registration_login_order(self):
        token=self.token("/register")
        fields={"name":"review-shop","email":"reviewer@example.com","pass":"Synthetic-Bookshop-123","re_pass":"mismatch","contact":"","csrf":token}
        self.assertIn("Passwords do not match",self.request("/register",fields,400))
        fields["re_pass"]=fields["pass"]
        self.assertIn("Registration successful",self.request("/register",fields))
        self.assertIn("Username already exists",self.request("/register",fields,409))
        self.assertIn("Invalid username or password",self.login("wrong",401))
        self.assertIn("Invalid username or password",self.request("/login",{"name":"' OR 1=1 --","pass":"irrelevant","csrf":self.token("/login")},401))
        self.assertIn("Welcome",self.login())
        token=self.token("/order?book=B1")
        order={"book":"B1","recipient":"Review Customer","email":"reviewer@example.com","address":"","city":"Sample City","csrf":token}
        self.assertIn("Delivery details are required",self.request("/order",order,400))
        order["address"]="Example Street"
        saved=self.request("/order",order)
        self.assertIn("Order confirmed",saved)
        self.assertIn("Leadership: Theory and Practice",saved)
        self.assertIn("5000 MMK",saved)
        # Independent session: order must persist, not merely appear on the confirmation page.
        self.client=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        self.login()
        listing=self.request("/orders")
        self.assertIn("Leadership: Theory and Practice",listing)
        self.assertEqual(listing.count('data-order-id='),1)
    def test_signedout_order_refusal(self):
        self.assertIn("Sign in",self.request("/order?book=B1"))

if __name__=="__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("--base",required=True)
    BASE=parser.parse_args().base.rstrip("/")
    unittest.main(argv=["smoke.py"],verbosity=2)
