# cadastro com sucesso: estoque nasce em zero
POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 1001, "preco": 59.90}
HTTP 201
[Asserts]
jsonpath "$.codigo" == 1001
jsonpath "$.preco" == 59.9
jsonpath "$.estoque" == 0

# código repetido
POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 1001, "preco": 10}
HTTP 409

# preço negativo
POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 1002, "preco": -1}
HTTP 400
[Asserts]
jsonpath "$.erros[0].campo" == "preco"
jsonpath "$.erros[0].chave" == "produto.preco.nao.negativo"

# cadastro com estoque inicial e consulta do saldo gravado
POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 1003, "preco": 59.90, "estoque": 20}
HTTP 201
[Asserts]
jsonpath "$.estoque" == 20

GET {{base}}/loja/produto/1003/estoque
HTTP 200
[Asserts]
jsonpath "$.estoque" == 20

# estoque zero explícito
POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 1004, "preco": 59.90, "estoque": 0}
HTTP 201
[Asserts]
jsonpath "$.estoque" == 0

# estoque inicial negativo não cria produto
POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 1005, "preco": 59.90, "estoque": -1}
HTTP 400
[Asserts]
jsonpath "$.erros[0].campo" == "estoque"
jsonpath "$.erros[0].chave" == "produto.estoque.inicial.nao.negativo"

GET {{base}}/loja/produto/1005/estoque
HTTP 404
