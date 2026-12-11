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
