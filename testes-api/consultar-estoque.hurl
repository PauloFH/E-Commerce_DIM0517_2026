POST {{base}}/loja/produto
Content-Type: application/json
{"codigo": 2001, "preco": 10}
HTTP 201

# produto recém-cadastrado
GET {{base}}/loja/produto/2001/estoque
HTTP 200
[Asserts]
jsonpath "$.codigo" == 2001
jsonpath "$.estoque" == 0

# código inexistente
GET {{base}}/loja/produto/2999/estoque
HTTP 404
