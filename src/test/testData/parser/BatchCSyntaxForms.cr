macro included
  abstract def default_validations
end

macro scope_helper(type, name)
  def self.run
    raise "#{self} migration class has no {{name.id}}"
    {{ type }}.exec("REFRESH #{concurrent ? "CONCURRENTLY" : ""} #{{{ type }}.table_name}")
    fail "Expected {{name}} but #{%executed_amount} were."
  end
end

macro multi_control(definitions)
  {%
    # Comment inside macro control
    x = {} of Nil => Nil
    x[:a] ||= 1
    msg = "part 1 " \
          "part 2 #{x.is_a?(HashLiteral)}"
  %}
end

struct BlankCheck
  def blank? : Bool
    nil?
  end
end

class Controller
  def happy_path(
    @[MyAnnotation]
    value : Float64,
  ) : Float64
    value
  end
end

def hash_and_ternary(name, command, env_key, default_env, parameters)
  aliases = name === command.name ? self.command_aliases_text command : ""
  populate({env_key => env = default_env})
  {parameters.map { |(_, (value, _))| value }, parameters.map { |(_, (_, type))| type }, aliases, env}
end

def macro_call_forms(entity, types, class_metadata, ivar, idx, default_arg, ann)
  {% for type in [:commit] %}
    after_{{type.id}} :set_{{type.id}}, on: {{type}}
    pointerof(entity.@{{ivar.id}}).value = 1
    {
      {% index = -1 %}
      {{type}}: types[{{index += 1}}],
    }
    {{
      types.map do |t|
        # Comment inside macro interpolation
        cfg = {} of Nil => Nil
        cfg
      end
    }}
    class_metadata.add(
      {{ default_arg ? "#{default_arg},".id : "".id }}
      {{ ann.named_args.double_splat }}
    )
    {{ "describe".id }} "spec", focus: true{% if idx %}, tags: {{idx}}{% end %} do
      raise "missing '#{%parameter.name}'"
    end
  {% end %}
end
