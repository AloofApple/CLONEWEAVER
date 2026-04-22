import ast
import astpretty

test = "a = b + c"

tree = ast.parse(test)

astpretty.pprint(tree)